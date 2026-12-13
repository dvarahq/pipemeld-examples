import java.net.SocketTimeoutException;
import java.sql.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.apache.camel.CamelExecutionException;
import org.apache.camel.impl.DefaultCamelContext;
import org.apache.camel.builder.RouteBuilder;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ShipmentTest {
    record Parcel(String operation, String destination) {}

    // Each successful insert commits before the simulated network failure.
    static long book(String url, Parcel parcel) throws SQLException {
        try (var db = DriverManager.getConnection(url);
             var insert = db.prepareStatement("INSERT INTO shipments(op,dest) VALUES (?,?)");
             var find = db.prepareStatement("SELECT id,dest FROM shipments WHERE op=?")) {
            insert.setString(1, parcel.operation());
            insert.setString(2, parcel.destination());
            try {
                insert.executeUpdate();
            } catch (SQLException duplicate) {
                if (!"23505".equals(duplicate.getSQLState())) throw duplicate;
            }
            find.setString(1, parcel.operation());
            try (var row = find.executeQuery()) {
                if (!row.next()) throw new IllegalStateException("missing booking");
                if (!row.getString("dest").equals(parcel.destination()))
                    throw new IllegalArgumentException("destination conflict");
                return row.getLong("id");
            }
        }
    }

    @Test void retryAfterCommit() throws Exception {
        String url = "jdbc:h2:mem:warehouse";
        var calls = new AtomicInteger();
        try (var db = DriverManager.getConnection(url); var sql = db.createStatement();
             var camel = new DefaultCamelContext()) {
            sql.execute("CREATE TABLE shipments(id BIGINT GENERATED ALWAYS AS IDENTITY, " +
                        "op VARCHAR UNIQUE NOT NULL, dest VARCHAR NOT NULL)");
            camel.addRoutes(new RouteBuilder() {
                public void configure() {
                    onException(SocketTimeoutException.class).maximumRedeliveries(1).redeliveryDelay(0);
                    from("direct:ship").process(exchange -> {
                        var parcel = exchange.getMessage().getBody(Parcel.class);
                        long id = book(url, parcel);
                        if (calls.incrementAndGet() == 1)
                            throw new SocketTimeoutException("reply lost after commit");
                        exchange.getMessage().setBody(id);
                    });
                }
            });
            camel.start();
            try (var sender = camel.createProducerTemplate()) {
                var one = new Parcel("order-4821-parcel-1", "office-7");
                long first = sender.requestBody("direct:ship", one, Long.class);
                assertEquals(2, calls.get());
                assertEquals(first, sender.requestBody("direct:ship", one, Long.class));
                var conflict = assertThrows(CamelExecutionException.class, () ->
                    sender.requestBody("direct:ship", new Parcel(one.operation(), "office-9")));
                assertInstanceOf(IllegalArgumentException.class, conflict.getCause());
                var two = new Parcel("order-4821-parcel-2", "office-7");
                try (var workers = Executors.newFixedThreadPool(2)) {
                    Callable<Long> send = () -> sender.requestBody("direct:ship", two, Long.class);
                    var left = workers.submit(send);
                    var right = workers.submit(send);
                    assertEquals(left.get(), right.get());
                    assertNotEquals(first, left.get());
                }
                try (var count = sql.executeQuery("SELECT COUNT(*) FROM shipments")) {
                    assertTrue(count.next());
                    assertEquals(2, count.getInt(1));
                }
            }
        }
    }
}
