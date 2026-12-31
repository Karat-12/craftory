package in.crafttory.crafttory_backend;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

class CrafttoryBackendApplicationTests {
	@Test
	void generatedApplicationUsesTheEstablishedPackage() {
		assertThat(CrafttoryBackendApplication.class.getPackageName())
				.isEqualTo("in.crafttory.crafttory_backend");
	}

}
