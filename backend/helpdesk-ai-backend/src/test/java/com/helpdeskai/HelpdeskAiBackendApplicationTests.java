package com.helpdeskai;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// Levanta el contexto completo sobre H2 en memoria (no necesita la base de datos de Supabase).
@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:contexto;DB_CLOSE_DELAY=-1",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=create-drop"
})
class HelpdeskAiBackendApplicationTests {

	@Test
	void contextLoads() {
	}

}
