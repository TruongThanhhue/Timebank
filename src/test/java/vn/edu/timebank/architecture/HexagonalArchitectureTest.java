package vn.edu.timebank.architecture;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;
import static org.junit.jupiter.api.Assertions.fail;

class HexagonalArchitectureTest {
    private static final String ROOT = "vn.edu.timebank.";
    private static final JavaClasses CODE = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .withImportOption(location -> !location.contains("/timebank/desktop/")) // form Swing chỉ gọi REST API, không thuộc module nào
            .importPackages("vn.edu.timebank");

    @Test
    void businessCodeHasAnExplicitLayer() {
        classes().that().resideOutsideOfPackages("vn.edu.timebank", ROOT + "bootstrap..")
                .should().resideInAnyPackage(
                        ROOT + "*.domain..", ROOT + "*.application.port.in..",
                        ROOT + "*.application.port.out..", ROOT + "*.application.service..",
                        ROOT + "*.adapter.in..", ROOT + "*.adapter.out..",
                        ROOT + "*.infrastructure..")
                .check(CODE);
        classes().that().resideInAPackage(ROOT + "shared..")
                .should().resideInAPackage(ROOT + "shared.domain..")
                .check(CODE);
    }

    @Test
    void domainUsesOnlyJavaAndDomainTypes() {
        classes().that().resideInAPackage(ROOT + "*.domain..")
                .should().onlyDependOnClassesThat().resideInAnyPackage(
                        "java.lang..", "java.math..", "java.time..", "java.util..",
                        "java.text..", "java.nio.charset", ROOT + "*.domain..")
                .check(CODE);
    }

    @Test
    void applicationIsIndependentOfFrameworksAndAdapters() {
        classes().that().resideInAPackage(ROOT + "*.application..")
                .should().onlyDependOnClassesThat().resideInAnyPackage(
                        "java.lang..", "java.math..", "java.time..", "java.util..",
                        "java.text..", ROOT + "*.domain..", ROOT + "*.application..")
                .check(CODE);
    }

    @Test
    void portsDoNotDependOnServicesOrTheOppositePort() {
        for (String direction : new String[]{"in", "out"}) {
            String ownPort = ROOT + "*.application.port." + direction + "..";
            String allowedDomain = direction.equals("in") ? ROOT + "shared.domain.." : ROOT + "*.domain..";
            classes().that().resideInAPackage(ownPort)
                    .should().onlyDependOnClassesThat().resideInAnyPackage(
                            "java.lang..", "java.math..", "java.time..", "java.util..",
                            "java.text..", allowedDomain, ownPort)
                    .check(CODE);
        }
    }

    @Test
    void inboundAdaptersUseOnlyTheInputContract() {
        noClasses().that().resideInAPackage(ROOT + "*.adapter.in..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        ROOT + "*.application.service..", ROOT + "*.application.port.out..",
                        ROOT + "*.adapter.out..", ROOT + "*.infrastructure..", ROOT + "*.domain..",
                        "java.sql..", "javax.sql..", "org.springframework.jdbc..",
                        "jakarta.persistence..", "org.springframework.data..")
                .check(CODE);
    }

    @Test
    void outgoingAdaptersDoNotReachIntoControllersOrServices() {
        noClasses().that().resideInAPackage(ROOT + "*.adapter.out..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        ROOT + "*.adapter.in..", ROOT + "*.application.service..",
                        ROOT + "*.infrastructure..")
                .check(CODE);
    }

    @Test
    void transactionDecoratorsStayIndependentOfConcreteAdapters() {
        noClasses().that().resideInAPackage(ROOT + "*.infrastructure..")
                .should().dependOnClassesThat().resideInAPackage(ROOT + "*.adapter..")
                .check(CODE);
    }

    @Test
    void modulesCommunicateThroughOutputAdaptersAndPublicInputPorts() {
        for (JavaClass source : CODE) {
            String from = moduleOf(source);
            if (from.isEmpty()) {
                if (!source.getName().equals(ROOT + "TimeBankApplication")) {
                    fail("Unexpected class in the application root: " + source.getName());
                }
                continue;
            }
            if (from.equals("bootstrap")) {
                continue;
            }
            for (var dependency : source.getDirectDependenciesFromSelf()) {
                JavaClass target = dependency.getTargetClass();
                if (!target.getPackageName().startsWith(ROOT) &&
                        !target.getPackageName().equals("vn.edu.timebank")) {
                    continue;
                }
                String to = moduleOf(target);
                if (from.equals(to) || inside(target, "shared", "domain")) {
                    continue;
                }
                if (!from.equals("shared") && !to.equals("bootstrap")
                        && inside(source, from, "adapter.out")
                        && inside(target, to, "application.port.in")) {
                    continue;
                }
                fail("Forbidden module dependency: " + dependency.getDescription());
            }
        }
    }

    private static boolean inside(JavaClass type, String module, String layer) {
        String prefix = ROOT + module + "." + layer;
        return type.getPackageName().equals(prefix) || type.getPackageName().startsWith(prefix + ".");
    }

    private static String moduleOf(JavaClass type) {
        String packageName = type.getPackageName();
        return packageName.startsWith(ROOT)
                ? packageName.substring(ROOT.length()).split("\\.", 2)[0] : "";
    }

    @Test
    void modulesHaveNoDependencyCycles() {
        slices().matching(ROOT + "(*)..").should().beFreeOfCycles().check(CODE);
    }
}
