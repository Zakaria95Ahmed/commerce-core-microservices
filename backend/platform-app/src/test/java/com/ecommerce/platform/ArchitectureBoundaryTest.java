package com.ecommerce.platform;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

/**
 * Enforces Modular Monolith architectural constraints per Technical Specification v2.1:
 * 1. Only module.api.* is public; internal packages cannot be imported by other modules.
 * 2. Module dependency graph must remain a strict DAG (zero cycles).
 * 3. Shared kernel cannot depend on domain modules.
 * 4. Lombok is strictly forbidden.
 */
class ArchitectureBoundaryTest {

    private static final List<String> DOMAIN_MODULES = List.of(
            "identity", "catalog", "media", "inventory", "customer",
            "ordering", "payment", "promotion", "notification", "erp",
            "currency", "settings", "support", "reporting", "audit"
    );

    private static JavaClasses importedClasses;

    @BeforeAll
    static void loadClasses() {
        importedClasses = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.ecommerce");
    }

    @Test
    void domainModulesShouldOnlyExposeApiPackage() {
        for (String module : DOMAIN_MODULES) {
            String modulePackage = "com.ecommerce." + module;
            ArchRule rule = noClasses()
                    .that().resideOutsideOfPackage(modulePackage + "..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            modulePackage + ".domain..",
                            modulePackage + ".application..",
                            modulePackage + ".infrastructure..",
                            modulePackage + ".web..",
                            modulePackage + ".bootstrap.."
                    )
                    .allowEmptyShould(true)
                    .because("Module '" + module + "' internal packages are private; cross-module calls must use com.ecommerce." + module + ".api..");

            rule.check(importedClasses);
        }
    }

    @Test
    void topLevelPackagesMustBeFreeOfCycles() {
        slices()
                .matching("com.ecommerce.(*)..")
                .should().beFreeOfCycles()
                .allowEmptyShould(true)
                .check(importedClasses);
    }

    @Test
    void sharedKernelMustNotDependOnDomainModules() {
        String[] modulePatterns = DOMAIN_MODULES.stream()
                .map(m -> "com.ecommerce." + m + "..")
                .toArray(String[]::new);

        noClasses()
                .that().resideInAPackage("com.ecommerce.sharedkernel..")
                .should().dependOnClassesThat().resideInAnyPackage(modulePatterns)
                .allowEmptyShould(true)
                .check(importedClasses);
    }

    @Test
    void lombokMustNeverBeUsed() {
        noClasses()
                .should().dependOnClassesThat().resideInAPackage("lombok..")
                .allowEmptyShould(true)
                .check(importedClasses);
    }
}