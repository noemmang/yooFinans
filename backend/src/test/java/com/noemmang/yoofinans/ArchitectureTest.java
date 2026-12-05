package com.noemmang.yoofinans;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.noemmang.yoofinans.instruments.domain.Instrument;
import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;

// Reglas de la arquitectura hexagonal: domain no depende de nada externo, application solo de domain y los adaptadores de application
class ArchitectureTest {

    private static JavaClasses classes;

    // Importa solo el código de la aplicación, sin los tests
    @BeforeAll
    static void importClasses() {
        classes = new ClassFileImporter().withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.noemmang.yoofinans");
    }

    @Test
    void domainDoesNotDependOnApplicationOrAdapters() {
        noClasses().that().resideInAPackage("..domain..")
                .should().dependOnClassesThat().resideInAnyPackage("..application..", "..adapter..")
                .check(classes);
    }

    // Excepción consciente: Instrument es a la vez dominio y entidad JPA
    @Test
    void domainDoesNotUseSpringOrJpaExceptInstrument() {
        noClasses().that().resideInAPackage("..domain..").and().doNotHaveFullyQualifiedName(Instrument.class.getName())
                .should().dependOnClassesThat()
                .resideInAnyPackage("org.springframework..", "jakarta.persistence..", "org.hibernate..")
                .check(classes);
    }

    @Test
    void applicationDoesNotDependOnAdapters() {
        noClasses().that().resideInAPackage("..application..")
                .should().dependOnClassesThat().resideInAPackage("..adapter..")
                .check(classes);
    }

    @Test
    void applicationDoesNotUseJpa() {
        noClasses().that().resideInAPackage("..application..")
                .should().dependOnClassesThat().resideInAnyPackage("jakarta.persistence..", "org.hibernate..")
                .check(classes);
    }

        // Excepción consciente: los casos de uso solo pueden usar estas anotaciones de Spring y los tipos internos de @Transactional
    @Test
    void applicationUsesOnlyAllowedSpringAnnotations() {
        DescribedPredicate<JavaClass> notAllowedSpring = JavaClass.Predicates.resideInAPackage("org.springframework..")
                .and(DescribedPredicate.not(JavaClass.Predicates.belongToAnyOf(Service.class, Transactional.class,
                        Profile.class, Isolation.class, Propagation.class)));

        noClasses().that().resideInAPackage("..application..")
                .should().dependOnClassesThat(notAllowedSpring)
                .check(classes);
    }

    @Test
    void inboundAdaptersDoNotDependOnOutboundAdapters() {
        noClasses().that().resideInAPackage("..adapter.in..")
                .should().dependOnClassesThat().resideInAPackage("..adapter.out..")
                .check(classes);
    }
}