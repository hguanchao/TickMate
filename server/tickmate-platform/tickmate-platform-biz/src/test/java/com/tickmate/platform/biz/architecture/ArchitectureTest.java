package com.tickmate.platform.biz.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

/**
 * 用自动规则约束依赖方向，避免代码重新退化为跨包循环引用。
 */
@AnalyzeClasses(
        packages = "com.tickmate.platform.biz",
        importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule controllersMustNotAccessMappers =
            noClasses()
                    .that().haveSimpleNameEndingWith("Controller")
                    .should().dependOnClassesThat().haveSimpleNameEndingWith("Mapper");

    @ArchTest
    static final ArchRule genericJobMustNotDependOnBusinessFeatures =
            noClasses()
                    .that().resideInAPackage("..ticket.job..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "..chat..",
                            "..ticket.rag..",
                            "..ticket.eval..",
                            "..ticket.order..",
                            "..ticket.subscription..");

    @ArchTest
    static final ArchRule topLevelBusinessPackagesMustBeFreeOfCycles =
            slices()
                    .matching("com.tickmate.platform.biz.(*)..")
                    .should().beFreeOfCycles();

    @ArchTest
    static final ArchRule ticketSubpackagesMustBeFreeOfCycles =
            slices()
                    .matching("com.tickmate.platform.biz.ticket.(*)..")
                    .should().beFreeOfCycles();

    @ArchTest
    static final ArchRule controllersMustReturnDtoOrVo =
            noClasses()
                    .that().haveSimpleNameEndingWith("Controller")
                    .should().dependOnClassesThat().resideInAPackage("..api..entity..");
}
