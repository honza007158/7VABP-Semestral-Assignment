package honzacode.semester_assignment.shared.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

@AnalyzeClasses(
        packages = "honzacode.semester_assignment",
        importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule controllersMustUseServicesInsteadOfRepositories =
            noClasses().that().haveSimpleNameEndingWith("Controller")
                    .should().dependOnClassesThat().haveSimpleNameEndingWith("Repository")
                    .because("controllers must use service contracts instead of persistence repositories");

    @ArchTest
    static final ArchRule sharedCoreMustNotDependOnFeatureSlices =
            noClasses().that().resideInAnyPackage(
                            "honzacode.semester_assignment.shared.exception..",
                            "honzacode.semester_assignment.shared.filter..",
                            "honzacode.semester_assignment.shared.web..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "honzacode.semester_assignment.auth..",
                            "honzacode.semester_assignment.campaign..",
                            "honzacode.semester_assignment.category..",
                            "honzacode.semester_assignment.customer..",
                            "honzacode.semester_assignment.order..",
                            "honzacode.semester_assignment.product..",
                            "honzacode.semester_assignment.report..")
                    .because("shared exception, filter, and web code must remain feature-independent");

    @ArchTest
    static final ArchRule featureSlicesMustBeAcyclic =
            slices().matching("honzacode.semester_assignment.(*)..")
                    .should().beFreeOfCycles()
                    .ignoreDependency(
                            "honzacode.semester_assignment.shared.security.SecurityConfig",
                            "honzacode.semester_assignment.auth.JwtAuthFilter");

    @ArchTest
    static final ArchRule persistenceAndMapperTypesMustBelongToFeatureSlices =
            classes().that().haveSimpleNameEndingWith("Repository")
                    .or().haveSimpleNameEndingWith("Mapper")
                    .or().haveSimpleNameEndingWith("ServiceImpl")
                    .should().resideInAnyPackage(
                            "honzacode.semester_assignment.auth..",
                            "honzacode.semester_assignment.campaign..",
                            "honzacode.semester_assignment.category..",
                            "honzacode.semester_assignment.customer..",
                            "honzacode.semester_assignment.order..",
                            "honzacode.semester_assignment.product..",
                            "honzacode.semester_assignment.report..")
                    .because("repositories, mappers, and service implementations must remain inside a feature slice");
}
