# Apache Camel redelivery

[The order went through. The reply got lost.](https://pipemeld.com/articles/lost-acknowledgement/) by Arjun

Run `mvn test` from this directory with JDK 21 or 25 and Maven 3.9. Follow the [Camel route and simulated warehouse](src/test/java/ShipmentTest.java).

The first insert commits to H2 before the processor throws a timeout. Camel redelivers once. The test checks that the same operation returns its original ID, a changed destination raises a conflict, and two workers submitting parcel two get the same new ID. Expect two rows in total.

Change the second parcel’s key to the first parcel’s key and rerun. The distinct shipment ID assertion should fail. Restore the key before the next run. This exercise models the receiver’s database boundary, without a carrier or an external queue.
