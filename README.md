# PipeMeld examples

Run the exercises from [PipeMeld](https://pipemeld.com/) with JDK 21 or 25 and Maven 3.9. Maven downloads dependencies on the first run. All examples use synthetic data and run locally without accounts, API keys or a model server.

| Article | Example | What to check |
| --- | --- | --- |
| [What changes at $5,000?](https://pipemeld.com/articles/approval-threshold/) | [Fluxnova approval](process-automation/fluxnova-approval/) | Which task receives the revised amount? |
| [The order went through. The reply got lost.](https://pipemeld.com/articles/lost-acknowledgement/) | [Camel retry](integration/camel-retry/) | Can two deliveries create a second shipment? |
| [Does this inbox need an AI agent?](https://pipemeld.com/articles/inbox/) | [Spring AI triage](ai-agents/spring-ai-triage/) | Can a confident suggestion bypass a missing destination? |

## Run everything

```sh
git clone https://github.com/dvarahq/pipemeld-examples.git
cd pipemeld-examples
mvn test
```

Each linked folder is a self-contained Maven project. To run one example, open that folder and run `mvn test`. The human-review cases use a fixed Spring AI model reply, and the shipment tests use a temporary H2 database. No real shipments or customer messages are sent.
