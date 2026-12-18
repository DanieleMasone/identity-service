package com.dmasone.identity.architecture;

import com.dmasone.identity.IdentityServiceApplication;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import io.github.danielemasone.archrules.PackageBoundaries;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class IdentityArchitectureTest {

    private static final String ROOT = "com.dmasone.identity";
    private static final String API = ROOT + ".api..";
    private static final String CONTROLLERS = ROOT + ".api.controller..";
    private static final String MAPPERS = ROOT + ".api.mapper..";
    private static final String SERVICES = ROOT + ".service..";
    private static final String DOMAIN_MODELS = ROOT + ".domain.model..";
    private static final String REPOSITORIES = ROOT + ".domain.repository..";
    private static final String INFRASTRUCTURE = ROOT + ".infrastructure..";

    private static JavaClasses productionClasses;

    @BeforeAll
    static void importApplicationBytecode() throws URISyntaxException {
        var applicationLocation = IdentityServiceApplication.class.getProtectionDomain().getCodeSource().getLocation();
        productionClasses = new ClassFileImporter().importPath(Path.of(applicationLocation.toURI()));
    }

    @Test
    void importsHandwrittenAndGeneratedApplicationClasses() {
        assertThat(productionClasses).extracting(JavaClass::getName)
                .contains(
                        ROOT + ".api.controller.UsersV1Controller",
                        ROOT + ".api.controller.UsersV2Controller",
                        ROOT + ".api.generated.UsersV1Api",
                        ROOT + ".api.generated.UsersV2Api",
                        ROOT + ".api.generated.model.CreateUserRequestV1",
                        ROOT + ".api.generated.model.UserResponseV2",
                        ROOT + ".api.mapper.UserMapper",
                        ROOT + ".api.mapper.UserMapperImpl",
                        ROOT + ".service.UserServiceSupport",
                        ROOT + ".domain.model.User",
                        ROOT + ".domain.repository.UserRepository",
                        ROOT + ".infrastructure.exception.GlobalExceptionHandler")
                .doesNotContain(IdentityArchitectureTest.class.getName());
    }

    @Test
    void controllersDoNotAccessRepositoriesDirectly() {
        PackageBoundaries.forbidInternalDependencies(CONTROLLERS, REPOSITORIES).check(productionClasses);
    }

    @Test
    void domainModelsAndRepositoriesDoNotDependOnApiServicesOrInfrastructure() {
        PackageBoundaries.forbidInternalDependencies(
                List.of(DOMAIN_MODELS, REPOSITORIES), List.of(API, SERVICES, INFRASTRUCTURE))
                .check(productionClasses);
    }

    @Test
    void domainModelsDoNotAccessRepositoriesDirectly() {
        PackageBoundaries.forbidInternalDependencies(DOMAIN_MODELS, REPOSITORIES).check(productionClasses);
    }

    @Test
    void mappersDoNotDependOnControllersServicesOrRepositories() {
        PackageBoundaries.forbidInternalDependencies(
                List.of(MAPPERS), List.of(CONTROLLERS, SERVICES, REPOSITORIES))
                .check(productionClasses);
    }
}
