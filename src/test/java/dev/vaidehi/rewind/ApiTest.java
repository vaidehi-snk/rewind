package dev.vaidehi.rewind;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.TestExecutionListeners;
import org.springframework.test.context.support.DependencyInjectionTestExecutionListener;
import com.fasterxml.jackson.databind.ObjectMapper;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:tests;MODE=MySQL",
    "spring.jpa.hibernate.ddl-auto=create-drop","spring.profiles.active=test"})
@AutoConfigureMockMvc
@TestExecutionListeners(DependencyInjectionTestExecutionListener.class)
class ApiTest {
    @Autowired MockMvc http;
    @Autowired ObjectMapper json;
    final String input = """
        {"captured":100000,"events":[
          {"deliveryId":"D1","refundId":"R1","paise":40000},
          {"deliveryId":"D2","refundId":"R2","paise":20000},
          {"deliveryId":"D3","refundId":"R1","paise":40000}]}
        """;

    @Test void saveReadRenameDelete() throws Exception {
        String body = http.perform(post("/api/incidents").contentType("application/json").content(input))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long id = json.readTree(body).get("id").asLong();
        String path = "/api/incidents/"+id;
        http.perform(get(path)).andExpect(jsonPath("$.report.steps[2].originalPosition").value(1));
        http.perform(patch(path).contentType("application/json").content("{\"title\":\"Test\"}"))
            .andExpect(status().isOk());
        http.perform(get("/api/incidents")).andExpect(jsonPath("$.items[0].title").value("Test"));
        http.perform(delete(path)).andExpect(status().isNoContent());
        http.perform(get(path)).andExpect(status().isNotFound());
    }

    @Test void invalidTraces() throws Exception {
        for (String bad : new String[]{"{","{\"captured\":1,\"events\":[null]}",
                input.replace("40000","-1"),input.replace("40000","1.5"),input.replace("D3","!")})
            http.perform(post("/api/replay").contentType("application/json").content(bad))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").exists());
    }

    @Test void rejectInvalidPage() throws Exception {
        http.perform(get("/api/incidents?page=-1")).andExpect(status().isBadRequest());
    }

    @Test void isolateEndpoint() throws Exception {
        http.perform(post("/api/isolate").contentType("application/json").content(input))
            .andExpect(jsonPath("$.events.length()").value(2))
            .andExpect(jsonPath("$.events[1].deliveryId").value("D3"));
    }
}
