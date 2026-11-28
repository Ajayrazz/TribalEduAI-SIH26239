package in.tribaleduai.api;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import org.junit.jupiter.api.Test;

/**
 * Enforces modular-monolith boundaries (R§3.6, NFR-MAINT-01) so parallel teams cannot couple modules accidentally.
 * <ul>
 *   <li>modules are top-level packages under in.tribaleduai.api;</li>
 *   <li>{@code <module>.internal..} is private to its module;</li>
 *   <li>the shared kernel depends on no feature module;</li>
 *   <li>no dependency cycles between modules.</li>
 * </ul>
 */
class ModuleBoundaryTest {

	private static final String ROOT = "in.tribaleduai.api";
	private static final JavaClasses CLASSES = new ClassFileImporter()
			.withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
			.importPackages(ROOT);

	@Test
	void internalPackagesArePrivateToTheirModule() {
		classes().that().resideInAPackage(ROOT + ".*.internal..")
				.should(onlyBeAccessedFromOwnModule())
				.allowEmptyShould(true)
				.check(CLASSES);
	}

	@Test
	void sharedKernelDependsOnNoFeatureModule() {
		noClasses().that().resideInAPackage(ROOT + ".shared..")
				.should().dependOnClassesThat().resideOutsideOfPackages(ROOT + ".shared..", "java..", "javax..", "jakarta..",
						"org.springframework..", "org.slf4j..", "tools.jackson..", "com.fasterxml..", "software.amazon..",
						"io.swagger..")
				.check(CLASSES);
	}

	@Test
	void modulesAreFreeOfCycles() {
		slices().matching(ROOT + ".(*)..").should().beFreeOfCycles().check(CLASSES);
	}

	private static String moduleOf(JavaClass c) {
		String rest = c.getPackageName().substring(ROOT.length() + 1);
		int dot = rest.indexOf('.');
		return dot < 0 ? rest : rest.substring(0, dot);
	}

	private static ArchCondition<JavaClass> onlyBeAccessedFromOwnModule() {
		return new ArchCondition<>("only be accessed from their own module") {
			@Override
			public void check(JavaClass target, ConditionEvents events) {
				String owner = moduleOf(target);
				target.getDirectDependenciesToSelf().forEach(dep -> {
					JavaClass origin = dep.getOriginClass();
					if (origin.getPackageName().startsWith(ROOT + ".") && !moduleOf(origin).equals(owner)) {
						events.add(SimpleConditionEvent.violated(dep, dep.getDescription()));
					}
				});
			}
		};
	}
}
