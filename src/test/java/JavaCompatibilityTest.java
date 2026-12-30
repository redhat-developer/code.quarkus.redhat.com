import io.quarkus.code.model.ProjectDefinition;
import io.quarkus.code.model.Stream;
import io.quarkus.code.service.PlatformService;
import io.quarkus.code.service.QuarkusProjectService;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@QuarkusTest
@TestProfile(RedHatOfferingTest.TestProfile.class)
public class JavaCompatibilityTest {

    @Inject
    PlatformService platformService;

    @Inject
    QuarkusProjectService projectService;

    @Test
    void quarkus3StreamsShouldSupportJava17() {
        for (Stream stream : platformService.streams()) {
            boolean quarkus3 = stream.quarkusCoreVersion().startsWith("3.");
            assertTrue(stream.javaCompatibility().versions().contains(17) == quarkus3,
                    stream.key() + " " + stream.javaCompatibility());
        }
    }

    @Test
    void shouldGenerateJava17ProjectForQuarkus3Stream() throws Exception {
        Stream stream = platformService.streams().stream()
                .filter(s -> s.quarkusCoreVersion().startsWith("3."))
                .findFirst()
                .orElseThrow();
        byte[] zip = projectService.create(platformService.platformInfo(stream.key()),
                ProjectDefinition.builder()
                        .streamKey(stream.key())
                        .artifactId("java-17-app")
                        .javaVersion(17)
                        .build());
        String pom = readEntry(zip, "java-17-app/pom.xml");
        assertNotNull(pom);
        assertTrue(pom.contains("<maven.compiler.release>17</maven.compiler.release>"), pom);
        assertFalse(readEntry(zip, "java-17-app/src/main/docker/Dockerfile.jvm").contains("openjdk-25"));
    }

    private static String readEntry(byte[] zip, String name) throws IOException {
        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(zip))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (entry.getName().equals(name)) {
                    return new String(zis.readAllBytes(), StandardCharsets.UTF_8);
                }
            }
        }
        return null;
    }
}
