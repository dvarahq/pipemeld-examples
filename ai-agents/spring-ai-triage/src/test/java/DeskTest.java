import java.util.*;
import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.impl.DefaultCamelContext;
import org.finos.fluxnova.bpm.engine.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.*;
import static org.junit.jupiter.api.Assertions.*;

class DeskTest {
    static ProcessEngine engine;

    @BeforeAll static void deploy() {
        engine = ProcessEngineConfiguration.createStandaloneInMemProcessEngineConfiguration()
            .setJobExecutorActivate(false).buildProcessEngine();
        engine.getRepositoryService().createDeployment().addClasspathResource("desk.bpmn").deploy();
    }

    @AfterAll static void close() {
        if (engine != null) engine.close();
    }

    static String task(String process, Map<String,Object> variables) {
        var instance = engine.getRuntimeService().startProcessInstanceByKey(process, variables);
        String id = instance.getId();
        var current = engine.getTaskService().createTaskQuery().processInstanceId(id).singleResult();
        assertEquals(current.getName(), engine.getHistoryService().createHistoricTaskInstanceQuery()
            .processInstanceId(id).singleResult().getName());
        System.out.println(process + " -> " + current.getName());
        return current.getName();
    }

    @ParameterizedTest
    @CsvSource({"true,false,Request missing details", "false,true,Request missing details",
                "true,true,Review suggestion"})
    void triage(boolean parcel, boolean destination, String expected) throws Exception {
        // Fixed response intentionally overstates certainty. No credentials or provider calls.
        ChatModel fixture = prompt -> new ChatResponse(List.of(
            new Generation(new AssistantMessage("REROUTE"))));
        var assistant = ChatClient.create(fixture);
        try (var camel = new DefaultCamelContext()) {
            camel.addRoutes(new RouteBuilder() {
                public void configure() {
                    from("direct:inbox").process(exchange -> {
                        var message = exchange.getMessage();
                        String suggestion = assistant.prompt()
                            .system("Classify the delivery request as REROUTE, CANCEL or UNCLEAR.")
                            .user(message.getBody(String.class)).call().content();
                        assertEquals("REROUTE", suggestion);
                        message.setBody(task("intake", Map.of(
                            "suggestion", suggestion, "hasParcel", parcel, "hasDestination", destination)));
                    });
                }
            });
            camel.start();
            try (var template = camel.createProducerTemplate()) {
                assertEquals(expected, template.requestBody("direct:inbox",
                    "Please send the replacement to our new office.", String.class));
            }
        }
    }
}
