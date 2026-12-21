package com.noemmang.yoofinans;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.noemmang.yoofinans.instruments.domain.Instrument;
import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaCodeUnit;
import com.tngtech.archunit.core.domain.JavaField;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;

// Reglas de la arquitectura hexagonal (domain no depende de nada externo, application solo de domain, los adaptadores de application) y dinero siempre con BigDecimal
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

    // El dinero y las cantidades van con BigDecimal: ningún campo, retorno ni parámetro del código puede ser double o float
    @Test
    void noFieldMethodOrParameterUsesDoubleOrFloat() {
        Set<String> banned = Set.of("double", "float", "java.lang.Double", "java.lang.Float");
        List<String> offenders = new ArrayList<>();
        for (JavaClass javaClass : classes) {
            for (JavaField field : javaClass.getFields()) {
                if (banned.contains(field.getRawType().getName())) {
                    offenders.add(javaClass.getName() + "." + field.getName());
                }
            }
            for (JavaCodeUnit unit : javaClass.getCodeUnits()) {
                boolean badReturn = banned.contains(unit.getRawReturnType().getName());
                boolean badParameter = unit.getRawParameterTypes().stream().anyMatch(type -> banned.contains(type.getName()));
                if (badReturn || badParameter) {
                    offenders.add(javaClass.getName() + "." + unit.getName());
                }
            }
        }
        assertTrue(offenders.isEmpty(), "Usa BigDecimal en lugar de double o float: " + offenders);
    }
}
