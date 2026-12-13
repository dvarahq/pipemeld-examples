# Spring AI inbox triage

[Does this inbox need an AI agent?](https://pipemeld.com/articles/inbox/) by DIVI

Run `mvn test` from this directory with JDK 21 or 25 and Maven 3.9. The [Camel route](src/test/java/DeskTest.java) calls Spring AI ChatClient with a fixed model reply. The [Fluxnova process](src/test/resources/desk.bpmn) uses independently supplied parcel and destination flags.

Expect three passing cases. Missing either fact creates a request for details. When both are present a person reviews the suggestion. Change the model reply and its expected label together to see why the verified facts still control the task. This exercise measures handoff behavior only.

## Reproduce the cutoff calculation

Open [intake.csv](intake.csv) and enter `=D2-E2-C2` in F2. Fill through F13. Cases 02, 06, 09 and 12 still miss the cutoff even with instantaneous routing. The spreadsheet exercise is independent of the three Java tests.

See also [Human review for AI agents](https://pipemeld.com/human-review/).
