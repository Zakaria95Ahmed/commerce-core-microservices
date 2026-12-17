package com.ecommerce.catalog.bootstrap;

import com.ecommerce.catalog.domain.entity.Category;
import com.ecommerce.catalog.domain.entity.Product;
import com.ecommerce.catalog.infrastructure.persistence.CategoryRepository;
import com.ecommerce.catalog.infrastructure.persistence.ProductRepository;
import com.ecommerce.sharedkernel.money.Money;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@Profile("dev")
public class DevCatalogSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DevCatalogSeeder.class);

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    public DevCatalogSeeder(CategoryRepository categoryRepository, ProductRepository productRepository) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (productRepository.count() > 0) {
            return;
        }

        Map<String, Category> categories = categoryRepository.findAllByDeletedAtIsNullOrderBySortOrderAscIdAsc()
                .stream()
                .collect(Collectors.toMap(Category::getSlug, Function.identity()));

        Instant now = Instant.now();

        seed(categories.get("smart-watches"), "SW-PRO-001", "smart-watch-ultra-pro",
                "ساعة ذكية ألترا برو", "شاشة AMOLED ومقاومة للماء IP68",
                "ساعة ذكية متطورة لتتبع اللياقة ومعدل ضربات القلب ببطارية تدوم 10 أيام.",
                "شاشة 1.96 بوصة | بلوتوث 5.3 | مقاومة للماء IP68",
                "Smart Watch Ultra Pro", "AMOLED Display & IP68 Waterproof",
                "Advanced fitness and heart-rate smartwatch with 10-day battery life.",
                "1.96-inch AMOLED | Bluetooth 5.3 | IP68 Waterproof",
                "2450.00", "1899.00", 25, true, false, false, true, now);

        seed(categories.get("smart-tvs"), "TV-SAM-55", "samsung-55-4k-smart-tv",
                "تلفزيون سامسونج ذكي 55 بوصة 4K", "دقة Crystal UHD وتقنية HDR10+",
                "تلفزيون ذكي بإطار نحيف وتجربة ألوان واقعية مع نظام Tizen المدمج.",
                "55 بوصة | 4K UHD | 3 منافذ HDMI | واي فاي مدمج",
                "Samsung 55-inch 4K Smart TV", "Crystal UHD with HDR10+",
                "Slim bezel smart TV with vivid colors and built-in Tizen OS.",
                "55 inch | 4K UHD | 3x HDMI | Built-in Wi-Fi",
                "22900.00", "19999.00", 8, false, true, false, true, now);

        seed(categories.get("smartphones"), "PH-IP15-PM", "iphone-15-pro-max-256",
                "آيفون 15 برو ماكس 256 جيجا", "هيكل تيتانيوم ومعالج A17 Pro",
                "هاتف رائد بكاميرا احترافية 48 ميجابكسل وتكبير بصري 5x وشاشة ProMotion.",
                "256 جيجا | تيتانيوم | شاشة 6.7 بوصة 120Hz | USB-C",
                "iPhone 15 Pro Max 256GB", "Titanium build & A17 Pro chip",
                "Flagship smartphone with 48MP Pro camera, 5x telephoto, and ProMotion display.",
                "256GB | Titanium | 6.7-inch 120Hz | USB-C",
                "62000.00", "58500.00", 12, false, false, true, true, now);

        seed(categories.get("pc-accessories"), "MS-RD-908", "redragon-impact-gaming-mouse",
                "ماوس ألعاب ريد دراجون إمباكت", "دقة 12400 DPI وإضاءة RGB قابلة للبرمجة",
                "ماوس احترافي للألعاب بـ 12 زرًا جانبيًا ومستشعر بصري عالي الدقة.",
                "12400 DPI | إضاءة RGB | سلك مضفر | 18 زرًا",
                "Redragon Impact Gaming Mouse", "12400 DPI & Programmable RGB",
                "Pro MMO gaming mouse with 12 side buttons and high-precision optical sensor.",
                "12400 DPI | RGB Backlit | Braided Cable | 18 Buttons",
                "950.00", "749.00", 40, false, false, true, true, now);

        seed(categories.get("audio-headphones"), "HS-HX-CL3", "hyperx-cloud-3-gaming-headset",
                "سماعة ألعاب هايبر إكس كلاود 3", "صوت محيطي DTS وميكروفون عازل للضوضاء",
                "سماعة رأس مريحة لجلسات اللعب الطويلة مع وسائد ميموري فوم وهيكل ألمنيوم.",
                "درايفر 53mm | DTS Spatial Audio | USB-C و 3.5mm",
                "HyperX Cloud III Gaming Headset", "DTS Spatial Audio & Noise-Cancelling Mic",
                "Ultra-comfortable gaming headset with memory foam cushions and aluminum frame.",
                "53mm Drivers | DTS Spatial Audio | USB-C & 3.5mm",
                "4200.00", "3690.00", 18, false, false, true, true, now);

        seed(categories.get("pc-accessories"), "KB-MK-75", "mechanical-keyboard-rgb-75",
                "لوحة مفاتيح ميكانيكية RGB 75%", "سويتشات حمراء سريعة الاستجابة",
                "كيبورد ميكانيكي مدمج للكتابة والألعاب يدعم اللغة العربية والإنجليزية بإضاءة كاملة.",
                "سويتش أحمر | Hot-Swap | عربي/إنجليزي | USB-C",
                "Mechanical RGB Keyboard 75%", "Fast Linear Red Switches",
                "Compact mechanical keyboard for coding and gaming with Arabic/English keycaps.",
                "Red Switches | Hot-Swappable | AR/EN Keycaps | USB-C",
                "1850.00", null, 30, false, false, false, true, now);

        seed(categories.get("smart-watches"), "SW-FIT-02", "huawei-band-9-smart",
                "سوار هواوي الذكي باند 9", "تصميم فائق الخفة وتتبع نوم دقيق",
                "سوار رياضي خفيف الوزن بمقاومة ماء 5ATM وشحن سريع خلال 45 دقيقة.",
                "شاشة AMOLED 1.47 بوصة | بطارية 14 يومًا | 5ATM",
                "Huawei Band 9 Smart Band", "Ultra-lightweight & TruSleep Tracking",
                "Lightweight fitness tracker with 5ATM water resistance and 45-min fast charging.",
                "1.47-inch AMOLED | 14-day Battery | 5ATM",
                "1990.00", "1690.00", 35, false, false, false, false, now);

        seed(categories.get("smartphones"), "PH-S24-UL", "samsung-galaxy-s24-ultra",
                "سامسونج جالاكسي S24 ألترا", "قلم S-Pen ومزايا الذكاء الاصطناعي Galaxy AI",
                "هاتف رائد بكاميرا 200 ميجابكسل وشاشة مضادة للانعكاس وبطارية 5000 مللي أمبير.",
                "256 جيجا | 12 جيجا رام | S-Pen | كاميرا 200MP",
                "Samsung Galaxy S24 Ultra", "S-Pen & Galaxy AI Features",
                "Flagship phone featuring 200MP camera, anti-reflective display, and 5000mAh battery.",
                "256GB | 12GB RAM | S-Pen | 200MP Camera",
                "56000.00", null, 10, false, false, false, false, now);

        log.info("Seeded 8 bilingual dev catalog products.");
    }

    private void seed(
            Category category,
            String sku,
            String slug,
            String nameAr,
            String shortAr,
            String descAr,
            String specAr,
            String nameEn,
            String shortEn,
            String descEn,
            String specEn,
            String originalPrice,
            String promoPrice,
            int stock,
            boolean bestDeal,
            boolean adOne,
            boolean featured,
            boolean trending,
            Instant now
    ) {
        if (category == null) {
            return;
        }
        Money orig = Money.of(originalPrice, "EGP");
        Money promo = promoPrice == null ? null : Money.of(promoPrice, "EGP");
        Product product = Product.create(sku, slug, category, nameAr, shortAr, descAr, specAr, orig, promo, stock, null, now);
        product.upsertTranslation("en", nameEn, shortEn, descEn, specEn);
        product.updateFlags(bestDeal, adOne, featured, trending, now);
        productRepository.save(product);
    }
}