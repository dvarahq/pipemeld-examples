# Fluxnova approval threshold

[What changes at $5,000?](https://pipemeld.com/articles/approval-threshold/) by DIVI

From this directory, run `mvn test` with JDK 21 or 25 and Maven 3.9. The [nine cases](src/test/java/DeskTest.java) deploy [desk.bpmn](src/test/resources/desk.bpmn) in an embedded Fluxnova engine.

| Input | First waiting task |
| --- | --- |
| Approved 499999 cents | Notify approval |
| Approved 500000 cents | Confirm budget |
| Revision 2 with revision 1 approval | Purchase review |
| Missing amount | Correct amount |

Change `ge` to `gt` in the enhanced flow and rerun. The exact-threshold case should fail. Restore the comparison afterwards.

For the [process mining guide](https://pipemeld.com/process-mining/), inspect the task query and the historic task query in `task()`. Both refer to the same process instance. The test stops at the first waiting task, so its presence in history does not imply completion.
