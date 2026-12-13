import java.util.*;
import org.finos.fluxnova.bpm.engine.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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
    @CsvSource({
        "499999,1,1,approve,Notify approval",
        "500000,1,1,approve,Confirm budget",
        "500001,1,1,approve,Confirm budget",
        "500000,2,1,approve,Purchase review",
        "499999,2,1,approve,Purchase review",
        "500000,2,2,reject,Notify rejection",
        ",1,1,approve,Correct amount",
        "0,1,1,approve,Correct amount",
        "500000,1,1,pending,Purchase review"
    })
    void purchase(Integer cents, int revision, int recorded, String decision, String expected) {
        var vars = new HashMap<String,Object>();
        vars.put("cents", cents);
        vars.put("revision", revision);
        vars.put("decisionRevision", recorded);
        vars.put("decision", decision);
        assertEquals(expected, task("purchase", vars));
    }
}
