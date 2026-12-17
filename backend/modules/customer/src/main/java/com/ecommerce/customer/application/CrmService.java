package com.ecommerce.customer.application;

import com.ecommerce.customer.api.CrmAnalyticsPort;
import com.ecommerce.customer.api.CrmAnalyticsPort.OrderCustomerSnapshot;
import com.ecommerce.customer.api.CrmAnalyticsPort.RegisteredCustomerSnapshot;
import com.ecommerce.customer.domain.entity.CrmContact;
import com.ecommerce.customer.domain.entity.CrmInteraction;
import com.ecommerce.customer.domain.entity.CrmTask;
import com.ecommerce.customer.domain.entity.CustomerAddress;
import com.ecommerce.customer.domain.entity.CustomerProfile;
import com.ecommerce.customer.infrastructure.persistence.CrmContactRepository;
import com.ecommerce.customer.infrastructure.persistence.CrmInteractionRepository;
import com.ecommerce.customer.infrastructure.persistence.CrmTaskRepository;
import com.ecommerce.customer.infrastructure.persistence.CustomerProfileRepository;
import com.ecommerce.customer.web.dto.CrmDtos.CreateInteractionRequest;
import com.ecommerce.customer.web.dto.CrmDtos.CreateTaskRequest;
import com.ecommerce.customer.web.dto.CrmDtos.CrmCustomer360Response;
import com.ecommerce.customer.web.dto.CrmDtos.CrmCustomerSummaryResponse;
import com.ecommerce.customer.web.dto.CrmDtos.CrmInteractionResponse;
import com.ecommerce.customer.web.dto.CrmDtos.CrmKpiSummaryResponse;
import com.ecommerce.customer.web.dto.CrmDtos.CrmOrderBriefResponse;
import com.ecommerce.customer.web.dto.CrmDtos.CrmOverviewResponse;
import com.ecommerce.customer.web.dto.CrmDtos.CrmTaskResponse;
import com.ecommerce.customer.web.dto.CrmDtos.CrmTicketBriefResponse;
import com.ecommerce.customer.web.dto.CrmDtos.UpsertCrmContactRequest;
import com.ecommerce.customer.web.dto.CustomerDtos.CustomerAddressResponse;
import com.ecommerce.sharedsecurity.AuthenticatedUser;
import com.ecommerce.sharedweb.error.DomainException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class CrmService {

    private static final BigDecimal VIP_SPEND_THRESHOLD = new BigDecimal("10000");
    private static final BigDecimal LOYAL_VIP_SPEND_THRESHOLD = new BigDecimal("3000");

    private final CustomerProfileRepository profileRepository;
    private final CrmContactRepository contactRepository;
    private final CrmInteractionRepository interactionRepository;
    private final CrmTaskRepository taskRepository;
    private final ObjectProvider<CrmAnalyticsPort> analyticsPortProvider;

    public CrmService(
            CustomerProfileRepository profileRepository,
            CrmContactRepository contactRepository,
            CrmInteractionRepository interactionRepository,
            CrmTaskRepository taskRepository,
            ObjectProvider<CrmAnalyticsPort> analyticsPortProvider
    ) {
        this.profileRepository = profileRepository;
        this.contactRepository = contactRepository;
        this.interactionRepository = interactionRepository;
        this.taskRepository = taskRepository;
        this.analyticsPortProvider = analyticsPortProvider;
    }

    public CrmOverviewResponse getOverview() {
        Instant now = Instant.now();
        LocalDate today = LocalDate.now(ZoneOffset.UTC);

        List<CrmCustomerSummaryResponse> customers = buildUnifiedCustomerList(now);
        List<CrmTask> allTasks = taskRepository.findAllByOrderByDueDateAscCreatedAtDesc();

        int openTasksCount = 0;
        int overdueTasksCount = 0;
        List<CrmTaskResponse> upcomingTasks = new ArrayList<>();
        for (CrmTask t : allTasks) {
            if (t.isOpen()) {
                openTasksCount++;
                if (t.isOverdue(today)) {
                    overdueTasksCount++;
                }
                if (upcomingTasks.size() < 12) {
                    upcomingTasks.add(toTaskResponse(t, today));
                }
            }
        }

        Instant thirtyDaysAgo = now.minus(Duration.ofDays(30));
        int newLast30 = 0;
        int repeatCount = 0;
        int buyersCount = 0;
        long totalValidOrders = 0;
        BigDecimal totalClv = BigDecimal.ZERO;
        Map<String, Long> segmentCounts = new LinkedHashMap<>();
        for (String seg : List.of("VIP", "LOYAL", "NEW", "REGULAR", "AT_RISK", "LEAD")) {
            segmentCounts.put(seg, 0L);
        }

        for (CrmCustomerSummaryResponse c : customers) {
            if (c.createdAt() != null && c.createdAt().isAfter(thirtyDaysAgo)) {
                newLast30++;
            }
            if (c.ordersCount() > 0) {
                buyersCount++;
            }
            if (c.ordersCount() >= 2) {
                repeatCount++;
            }
            totalValidOrders += c.completedOrdersCount();
            totalClv = totalClv.add(c.totalSpent());
            segmentCounts.merge(c.rfmSegment(), 1L, Long::sum);
        }

        double repeatRate = buyersCount == 0
                ? 0.0
                : BigDecimal.valueOf((repeatCount * 100.0) / buyersCount)
                .setScale(1, RoundingMode.HALF_UP)
                .doubleValue();

        BigDecimal overallAov = totalValidOrders == 0
                ? BigDecimal.ZERO
                : totalClv.divide(BigDecimal.valueOf(totalValidOrders), 2, RoundingMode.HALF_UP);

        CrmKpiSummaryResponse kpis = new CrmKpiSummaryResponse(
                customers.size(),
                newLast30,
                repeatCount,
                repeatRate,
                totalClv.setScale(2, RoundingMode.HALF_UP),
                overallAov,
                "EGP",
                openTasksCount,
                overdueTasksCount,
                segmentCounts
        );

        return new CrmOverviewResponse(kpis, customers, upcomingTasks, now);
    }

    public CrmCustomer360Response getCustomer360(String rawEmail) {
        String email = normalizeEmail(rawEmail);
        Instant now = Instant.now();
        LocalDate today = LocalDate.now(ZoneOffset.UTC);

        CrmCustomerSummaryResponse summary = buildUnifiedCustomerList(now).stream()
                .filter(c -> c.email().equalsIgnoreCase(email))
                .findFirst()
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "PROFILE_NOT_FOUND", "Customer not found in CRM"));

        List<CustomerAddressResponse> addresses = profileRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(p -> p.getEmail().equalsIgnoreCase(email))
                .findFirst()
                .map(p -> p.getAddresses().stream()
                        .sorted(Comparator.comparing(CustomerAddress::isDefaultAddress).reversed()
                                .thenComparing(CustomerAddress::getCreatedAt))
                        .map(a -> new CustomerAddressResponse(
                                a.getId(), a.getLabel(), a.getRecipientName(), a.getPhone(),
                                a.getCity(), a.getStreetAddress(), a.getNotes(), a.isDefaultAddress()
                        ))
                        .toList())
                .orElse(List.of());

        CrmAnalyticsPort port = analyticsPortProvider.getIfAvailable();
        List<CrmOrderBriefResponse> orders = port == null
                ? List.of()
                : port.fetchOrdersByCustomerEmail(email).stream()
                .map(o -> new CrmOrderBriefResponse(
                        o.id(), o.orderNumber(), o.trackingCode(), o.orderStatus(),
                        o.paymentStatus(), o.totalAmount(), o.currencyCode(), o.createdAt()
                ))
                .toList();

        List<CrmTicketBriefResponse> tickets = port == null
                ? List.of()
                : port.fetchTicketsByCustomerEmail(email).stream()
                .map(t -> new CrmTicketBriefResponse(
                        t.id(), t.ticketNumber(), t.trackingCode(), t.subject(),
                        t.status(), t.priority(), t.createdAt()
                ))
                .toList();

        List<CrmInteractionResponse> interactions = interactionRepository
                .findAllByCustomerEmailIgnoreCaseOrderByCreatedAtDesc(email).stream()
                .map(CrmService::toInteractionResponse)
                .toList();

        List<CrmTaskResponse> tasks = taskRepository
                .findAllByCustomerEmailIgnoreCaseOrderByCreatedAtDesc(email).stream()
                .map(t -> toTaskResponse(t, today))
                .toList();

        return new CrmCustomer360Response(summary, addresses, orders, tickets, interactions, tasks);
    }

    @Transactional
    public CrmCustomerSummaryResponse upsertContact(UpsertCrmContactRequest req) {
        String email = normalizeEmail(req.email());
        Instant now = Instant.now();

        CrmContact contact = contactRepository.findByEmailIgnoreCase(email)
                .map(existing -> {
                    existing.update(
                            req.fullName(), req.phone(), req.city(), req.tags(),
                            req.lifecycleStage(), req.marketingOptIn(),
                            req.acquisitionSource(), req.assignedOwner(), now
                    );
                    return existing;
                })
                .orElseGet(() -> CrmContact.create(
                        email, req.fullName(), req.phone(), req.city(), req.tags(),
                        req.lifecycleStage(), req.marketingOptIn(),
                        req.acquisitionSource(), req.assignedOwner(), now
                ));
        contactRepository.save(contact);

        return buildUnifiedCustomerList(now).stream()
                .filter(c -> c.email().equalsIgnoreCase(email))
                .findFirst()
                .orElseThrow();
    }

    @Transactional
    public CrmInteractionResponse addInteraction(CreateInteractionRequest req) {
        String actor = AuthenticatedUser.current().map(AuthenticatedUser::username).orElse("admin");
        CrmInteraction saved = interactionRepository.save(CrmInteraction.create(
                normalizeEmail(req.customerEmail()),
                req.channel(),
                req.summary(),
                req.details(),
                actor,
                Instant.now()
        ));
        return toInteractionResponse(saved);
    }

    @Transactional
    public void deleteInteraction(UUID id) {
        if (!interactionRepository.existsById(id)) {
            throw new DomainException(HttpStatus.NOT_FOUND, "INTERACTION_NOT_FOUND", "Interaction not found");
        }
        interactionRepository.deleteById(id);
    }

    @Transactional
    public CrmTaskResponse createTask(CreateTaskRequest req) {
        String actor = AuthenticatedUser.current().map(AuthenticatedUser::username).orElse("admin");
        CrmTask saved = taskRepository.save(CrmTask.create(
                normalizeEmail(req.customerEmail()),
                req.title(),
                req.description(),
                req.priority(),
                req.dueDate(),
                req.assignedTo(),
                actor,
                Instant.now()
        ));
        return toTaskResponse(saved, LocalDate.now(ZoneOffset.UTC));
    }

    @Transactional
    public CrmTaskResponse updateTaskStatus(UUID id, String status) {
        CrmTask task = taskRepository.findById(id)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "TASK_NOT_FOUND", "Task not found"));
        task.updateStatus(status, Instant.now());
        return toTaskResponse(taskRepository.save(task), LocalDate.now(ZoneOffset.UTC));
    }

    @Transactional
    public void deleteTask(UUID id) {
        if (!taskRepository.existsById(id)) {
            throw new DomainException(HttpStatus.NOT_FOUND, "TASK_NOT_FOUND", "Task not found");
        }
        taskRepository.deleteById(id);
    }

    private List<CrmCustomerSummaryResponse> buildUnifiedCustomerList(Instant now) {
        CrmAnalyticsPort port = analyticsPortProvider.getIfAvailable();

        List<CustomerProfile> profiles = profileRepository.findAllByOrderByCreatedAtDesc();
        List<CrmContact> contacts = contactRepository.findAllByOrderByUpdatedAtDesc();
        List<CrmInteraction> interactions = interactionRepository.findAllByOrderByCreatedAtDesc();
        List<CrmTask> tasks = taskRepository.findAllByOrderByDueDateAscCreatedAtDesc();

        List<RegisteredCustomerSnapshot> registeredUsers = port == null ? List.of() : port.fetchRegisteredCustomers();
        List<OrderCustomerSnapshot> orderSnapshots = port == null ? List.of() : port.fetchAllActiveOrderSnapshots();
        List<String> openTicketEmails = port == null ? List.of() : port.fetchOpenTicketEmails();

        Map<String, CustomerAccumulator> byEmail = new LinkedHashMap<>();

        // 1. Seed from Registered Customer Users
        for (RegisteredCustomerSnapshot u : registeredUsers) {
            String key = normalizeEmail(u.email());
            CustomerAccumulator acc = byEmail.computeIfAbsent(key, CustomerAccumulator::new);
            acc.userId = u.userId();
            acc.username = u.username();
            acc.registeredAccount = true;
            if (isBlank(acc.fullName)) acc.fullName = u.fullName();
            acc.recordCreated(u.createdAt());
        }

        // 2. Enrich from Customer Profiles & Addresses
        for (CustomerProfile p : profiles) {
            String key = normalizeEmail(p.getEmail());
            CustomerAccumulator acc = byEmail.computeIfAbsent(key, CustomerAccumulator::new);
            acc.userId = p.getUserId();
            acc.registeredAccount = true;
            if (!isBlank(p.getFullName())) acc.fullName = p.getFullName();
            if (!isBlank(p.getPhone())) acc.phone = p.getPhone();
            acc.addressesCount = p.getAddresses().size();
            p.getAddresses().stream()
                    .filter(CustomerAddress::isDefaultAddress)
                    .findFirst()
                    .or(() -> p.getAddresses().stream().findFirst())
                    .ifPresent(a -> {
                        if (isBlank(acc.city)) acc.city = a.getCity();
                        if (isBlank(acc.phone)) acc.phone = a.getPhone();
                    });
            acc.recordCreated(p.getCreatedAt());
        }

        // 3. Aggregate Real Orders (Registered + Guest Checkout Buyers)
        for (OrderCustomerSnapshot o : orderSnapshots) {
            String key = normalizeEmail(o.email());
            CustomerAccumulator acc = byEmail.computeIfAbsent(key, CustomerAccumulator::new);
            if (isBlank(acc.fullName)) acc.fullName = o.customerName();
            if (isBlank(acc.phone)) acc.phone = o.customerPhone();
            if (isBlank(acc.city)) acc.city = o.shippingCity();
            if (!isBlank(o.currencyCode())) acc.currencyCode = o.currencyCode();
            acc.ordersCount++;
            boolean excluded = "CANCELLED".equalsIgnoreCase(o.orderStatus()) || "RETURNED".equalsIgnoreCase(o.orderStatus());
            if (!excluded && o.totalAmount() != null) {
                acc.completedOrdersCount++;
                acc.totalSpent = acc.totalSpent.add(o.totalAmount());
            }
            if (acc.firstOrderAt == null || o.createdAt().isBefore(acc.firstOrderAt)) {
                acc.firstOrderAt = o.createdAt();
            }
            if (acc.lastOrderAt == null || o.createdAt().isAfter(acc.lastOrderAt)) {
                acc.lastOrderAt = o.createdAt();
            }
            acc.recordCreated(o.createdAt());
        }

        // 4. Merge Explicit CRM Contact Metadata & Manual Leads
        for (CrmContact c : contacts) {
            String key = normalizeEmail(c.getEmail());
            CustomerAccumulator acc = byEmail.computeIfAbsent(key, CustomerAccumulator::new);
            if (!isBlank(c.getFullName())) acc.fullName = c.getFullName();
            if (!isBlank(c.getPhone())) acc.phone = c.getPhone();
            if (!isBlank(c.getCity())) acc.city = c.getCity();
            acc.tags = c.tagList();
            acc.lifecycleStage = c.getLifecycleStage();
            acc.marketingOptIn = c.isMarketingOptIn();
            acc.acquisitionSource = c.getAcquisitionSource();
            acc.assignedOwner = c.getAssignedOwner();
            acc.recordCreated(c.getCreatedAt());
        }

        // 5. Count Interactions, Open Tasks & Open Support Tickets
        Map<String, Integer> interactionCounts = new HashMap<>();
        for (CrmInteraction i : interactions) {
            interactionCounts.merge(normalizeEmail(i.getCustomerEmail()), 1, Integer::sum);
        }

        Map<String, Integer> openTaskCounts = new HashMap<>();
        for (CrmTask t : tasks) {
            if (t.isOpen()) {
                openTaskCounts.merge(normalizeEmail(t.getCustomerEmail()), 1, Integer::sum);
            }
        }

        Map<String, Integer> openTicketCounts = new HashMap<>();
        for (String email : openTicketEmails) {
            openTicketCounts.merge(normalizeEmail(email), 1, Integer::sum);
        }

        return byEmail.values().stream()
                .map(acc -> acc.toSummary(
                        now,
                        openTaskCounts.getOrDefault(acc.email, 0),
                        openTicketCounts.getOrDefault(acc.email, 0),
                        interactionCounts.getOrDefault(acc.email, 0)
                ))
                .sorted(Comparator.comparing(CrmCustomerSummaryResponse::totalSpent).reversed()
                        .thenComparing(CrmCustomerSummaryResponse::ordersCount, Comparator.reverseOrder())
                        .thenComparing(CrmCustomerSummaryResponse::email))
                .toList();
    }

    private static CrmInteractionResponse toInteractionResponse(CrmInteraction i) {
        return new CrmInteractionResponse(
                i.getId(), i.getCustomerEmail(), i.getChannel(), i.getSummary(),
                i.getDetails(), i.getCreatedBy(), i.getCreatedAt()
        );
    }

    private static CrmTaskResponse toTaskResponse(CrmTask t, LocalDate today) {
        return new CrmTaskResponse(
                t.getId(), t.getCustomerEmail(), t.getTitle(), t.getDescription(),
                t.getPriority(), t.getStatus(), t.getDueDate(), t.isOverdue(today),
                t.getAssignedTo(), t.getCreatedBy(), t.getCreatedAt(), t.getCompletedAt()
        );
    }

    private static String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Email is required");
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static final class CustomerAccumulator {
        final String email;
        UUID userId;
        String username;
        String fullName;
        String phone;
        String city;
        boolean registeredAccount;
        List<String> tags = List.of();
        String lifecycleStage = "AUTO";
        boolean marketingOptIn = true;
        String acquisitionSource = "STOREFRONT";
        String assignedOwner;
        int ordersCount;
        int completedOrdersCount;
        BigDecimal totalSpent = BigDecimal.ZERO;
        String currencyCode = "EGP";
        Instant firstOrderAt;
        Instant lastOrderAt;
        int addressesCount;
        Instant createdAt;

        CustomerAccumulator(String email) {
            this.email = email;
        }

        void recordCreated(Instant candidate) {
            if (candidate == null) return;
            if (this.createdAt == null || candidate.isBefore(this.createdAt)) {
                this.createdAt = candidate;
            }
        }

        CrmCustomerSummaryResponse toSummary(Instant now, int openTasks, int openTickets, int interactionsCount) {
            long daysSinceLast = lastOrderAt == null ? -1L : Math.max(0L, Duration.between(lastOrderAt, now).toDays());
            BigDecimal aov = completedOrdersCount == 0
                    ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                    : totalSpent.divide(BigDecimal.valueOf(completedOrdersCount), 2, RoundingMode.HALF_UP);

            String computedSegment = computeRfmSegment(daysSinceLast);
            String effectiveSegment = !"AUTO".equals(lifecycleStage) ? lifecycleStage : computedSegment;
            int score = computeHealthScore(daysSinceLast, openTickets);

            String displayName = !isBlank(fullName)
                    ? fullName
                    : (!isBlank(username) ? username : email.substring(0, Math.max(1, email.indexOf('@'))));

            return new CrmCustomerSummaryResponse(
                    email,
                    userId,
                    username,
                    displayName,
                    phone,
                    city,
                    registeredAccount,
                    effectiveSegment,
                    lifecycleStage,
                    score,
                    tags,
                    marketingOptIn,
                    acquisitionSource,
                    assignedOwner,
                    ordersCount,
                    completedOrdersCount,
                    totalSpent.setScale(2, RoundingMode.HALF_UP),
                    aov,
                    currencyCode,
                    firstOrderAt,
                    lastOrderAt,
                    daysSinceLast,
                    addressesCount,
                    openTasks,
                    openTickets,
                    interactionsCount,
                    createdAt != null ? createdAt : now
            );
        }

        private String computeRfmSegment(long daysSinceLast) {
            if (ordersCount == 0) {
                return "LEAD";
            }
            if (totalSpent.compareTo(VIP_SPEND_THRESHOLD) >= 0
                    || (completedOrdersCount >= 3 && totalSpent.compareTo(LOYAL_VIP_SPEND_THRESHOLD) >= 0)) {
                return "VIP";
            }
            if (daysSinceLast > 60) {
                return "AT_RISK";
            }
            if (completedOrdersCount >= 2) {
                return "LOYAL";
            }
            if (daysSinceLast >= 0 && daysSinceLast <= 30) {
                return "NEW";
            }
            return "REGULAR";
        }

        private int computeHealthScore(long daysSinceLast, int openTickets) {
            int score = 20;
            if (registeredAccount) score += 10;
            if (marketingOptIn) score += 5;
            if (completedOrdersCount >= 1) score += 15;
            if (completedOrdersCount >= 2) score += 15;
            if (totalSpent.compareTo(new BigDecimal("2000")) >= 0) score += 10;
            if (totalSpent.compareTo(VIP_SPEND_THRESHOLD) >= 0) score += 15;
            if (daysSinceLast >= 0 && daysSinceLast <= 30) score += 10;
            else if (daysSinceLast > 60) score -= 15;
            if (openTickets > 0) score -= Math.min(15, openTickets * 5);
            return Math.max(5, Math.min(100, score));
        }
    }
}