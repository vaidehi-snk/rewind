# Walk through Rewind in IntelliJ

Start in src/main/java/dev/vaidehi/rewind. Press Shift twice in IntelliJ to search by class name. Run Rewind.main and open http://127.0.0.1:8080. Use the default duplicate example for each exercise.

## 1. Follow the HTTP request — lessons 2.1 to 2.5

In controller/ReplayController.java, put a breakpoint in replay(). Start Debug, then click Replay events. The browser sends POST /api/replay. Spring converts JSON to the Trace record via @RequestBody. Inspect trace.events(). The controller receives its services through its constructor. Spring creates and supplies these objects.

Why POST? The request contains a whole ordered trace. Previewing it writes nothing. POST /api/incidents explicitly saves a copy. PATCH changes only the name. DELETE removes the selected copy. There is no PUT because this version never replaces a saved trace.

## 2. Trace the business logic — lesson 2.4 and Java Collections

Step into service/ReplayEngine.java. Watch applied, prior, naive and guarded. Each row below shows the state after one loop iteration.

| Step | Incoming | Map keys | Every delivery | Guarded | Decision |
| --- | --- | --- | --- | --- | --- |
| 1 | D1 / R1 | R1 | ₹400 | ₹400 | APPLIED |
| 2 | D2 / R2 | R1, R2 | ₹600 | ₹600 | APPLIED |
| 3 | D3 / R1 | R1, R2 | ₹1,000 | ₹600 | DUPLICATE |

D3 is a new delivery of the original business operation. A set of delivery IDs would miss it. A map of refund ID to amount and original position lets us explain the decision. The map is local to one method call because Spring shares the service instance across requests.

Click Isolate cause. Removing D2 keeps D3 a duplicate. Removing D1 would make D3 valid. An over-limit error can require several earlier refunds, so the reducer checks the decision again after each removal.

## 3. Validate requests — lessons 2.6 to 2.8

Read dto/Replay.java and exception/ApiErrors.java. Set paise to -1. The annotation @Positive fails before the business logic runs. @RestControllerAdvice maps invalid input to HTTP 400. Now change the amount to 45000 on the third event. This is valid JSON and valid input. The report returns HTTP 200 with CONFLICT because R1 previously carried 40000.

## 4. Follow a save — module 3

Place a breakpoint in IncidentService.save. A Trace is an API object. Incident and Delivery are database entities. Each incident owns ordered deliveries. Cascade persists children with their parent. Delivery stores the foreign key. The unique pair is incident ID plus step number, since repeated refund IDs are exactly what the simulator needs to preserve.

Read IncidentRepository. The derived query sorts by descending ID and returns a Slice of Summary records. A list page avoids fetching every delivery. In read(), lazy children are accessed inside a transaction. In rename(), Hibernate detects changes to the managed entity and flushes them at commit. Delete cascades to the saved deliveries.

## 5. Prove you understand it

Open src/test/java/dev/vaidehi/rewind. RewindTest exercises the algorithm without Spring. ApiTest exercises HTTP mapping, validation and H2 persistence with MockMvc. Run both. Then add your own test for D1/R1 ₹400, D2/R1 ₹450 and D3/R1 ₹400. Predict all three decisions and the guarded total before running.

Explain the boundary in an interview. A real payment processor needs durable, transactionally enforced idempotency across concurrent requests and coordination with the payment provider. This project diagnoses a supplied event history. It cannot prevent a real provider from issuing a refund twice.
