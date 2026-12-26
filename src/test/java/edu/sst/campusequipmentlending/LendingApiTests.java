package edu.sst.campusequipmentlending;

import edu.sst.campusequipmentlending.ApiClient.Result;
import edu.sst.campusequipmentlending.repository.EquipmentItemRepository;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.IntFunction;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class LendingApiTests {

    private static final String DESK = """
            {"name":"Media Lab Lending Desk","email":"media-desk@example.test",
             "description":"Camera and audio equipment","tags":["media"]}""";

    @LocalServerPort
    int port;
    @Autowired
    LendingDeskProfileRepository profiles;
    @Autowired
    EquipmentItemRepository items;

    ApiClient api;

    @BeforeEach
    void startEmpty() {
        items.deleteAll();
        profiles.deleteAll();
        api = new ApiClient(port);
    }

    // ---- Lab walkthrough and reads ----

    @Test
    void walkthroughFromTheHandout() {
        Result desk = api.post("/api/profiles", DESK);
        assertThat(desk.status()).isEqualTo(201);
        assertThat(desk.raw().headers().firstValue("Location")).hasValue("/api/profiles/" + desk.id());

        Result camera = api.post("/api/listings", camera(desk.id()));
        assertThat(camera.status()).isEqualTo(201);
        assertThat(camera.raw().headers().firstValue("Location")).hasValue("/api/listings/" + camera.id());

        assertThat(ids(api.get("/api/profiles/search?tag=media"))).containsExactly(desk.id());
        assertThat(ids(api.get("/api/listings/search?tag=camera"))).containsExactly(camera.id());
        assertThat(ids(api.get("/api/listings/by-owner/" + desk.id()))).containsExactly(camera.id());
    }

    @Test
    void responsesContainExactlyTheDtoFields() {
        long desk = createDesk("a@example.test", "media");
        long item = api.post("/api/listings", camera(desk)).id();

        for (JsonNode body : List.of(api.get("/api/profiles/" + desk).body(),
                api.get("/api/profiles").body().get("content").get(0))) {
            assertThat(body.propertyNames())
                    .containsExactlyInAnyOrder("id", "name", "email", "description", "tags");
        }
        for (JsonNode body : List.of(api.get("/api/listings/" + item).body(),
                api.get("/api/listings").body().get("content").get(0))) {
            assertThat(body.propertyNames())
                    .containsExactlyInAnyOrder("id", "name", "description", "tags", "ownerId");
            assertThat(body.get("ownerId").asLong()).isEqualTo(desk);
        }
    }

    @Test
    void emptyResultsAreEmptyArrays() {
        long desk = createDeskWithoutListings();
        for (String path : List.of("/api/listings", "/api/listings/search?tag=none",
                "/api/profiles/search?tag=none", "/api/listings/by-owner/" + desk)) {
            Result result = api.get(path);
            assertThat(result.status()).as(path).isEqualTo(200);
            assertThat(result.body().get("content").isArray()).as(path).isTrue();
            assertThat(result.body().get("content").size()).as(path).isZero();
        }
    }

    @Test
    void ownerLookupReturnsOnlyThatOwnersListings() {
        long first = createDesk("a@example.test", "media");
        long second = createDesk("b@example.test", "media");
        long one = api.post("/api/listings", camera(first)).id();
        long two = api.post("/api/listings", camera(first)).id();
        long other = api.post("/api/listings", camera(second)).id();

        assertThat(ids(api.get("/api/listings/by-owner/" + first))).containsExactly(one, two);
        assertThat(ids(api.get("/api/listings/by-owner/" + second))).containsExactly(other);
    }

    // ---- Tags ----

    @ParameterizedTest
    @ValueSource(strings = {"media", "MEDIA", "mEdIa", "%20media%20"})
    void tagSearchIgnoresCase(String tag) {
        long desk = createDesk("a@example.test", "Media");
        long item = api.post("/api/listings", listing(desk, "\"MEDIA\"")).id();

        assertThat(ids(api.get("/api/profiles/search?tag=" + tag))).containsExactly(desk);
        assertThat(ids(api.get("/api/listings/search?tag=" + tag))).containsExactly(item);
    }

    @ParameterizedTest
    @ValueSource(strings = {"med", "edia", "medi%25", "medi_", "%25", "media-kit", "'%20or%20'1'='1"})
    void tagSearchMatchesCompleteTagsOnly(String tag) {
        long desk = createDesk("a@example.test", "media");
        api.post("/api/listings", listing(desk, "\"media\""));

        assertThat(api.get("/api/profiles/search?tag=" + tag).body().get("content").size()).isZero();
        assertThat(api.get("/api/listings/search?tag=" + tag).body().get("content").size()).isZero();
    }

    @Test
    void recordsWithSeveralTagsAreReturnedOnceWithAllTheirTags() {
        long desk = createDesk("a@example.test", "Video\",\" video \",\"Audio\",\"VIDEO");
        long item = api.post("/api/listings", listing(desk, "\"Lens\",\"lens\",\"camera\"")).id();

        Result found = api.get("/api/profiles/search?tag=video");
        assertThat(ids(found)).containsExactly(desk);
        assertThat(texts(found.body().get("content").get(0).get("tags"))).containsExactly("audio", "video");
        Result foundItems = api.get("/api/listings/search?tag=LENS");
        assertThat(ids(foundItems)).containsExactly(item);
        assertThat(texts(foundItems.body().get("content").get(0).get("tags"))).containsExactly("camera", "lens");
    }

    // ---- PUT and PATCH ----

    @Test
    void putReplacesEveryEditableFieldAndKeepsTheId() {
        long desk = createDesk("a@example.test", "media");
        long newOwner = createDesk("b@example.test", "tools");
        long item = api.post("/api/listings", camera(desk)).id();

        Result replacedDesk = api.put("/api/profiles/" + desk, """
                {"id":999,"name":"New","email":"NEW@example.test","description":"Changed","tags":["x","y"]}""");
        assertThat(replacedDesk.status()).isEqualTo(200);
        assertThat(replacedDesk.body().toString()).isEqualTo(
                "{\"id\":%d,\"name\":\"New\",\"email\":\"new@example.test\",\"description\":\"Changed\",\"tags\":[\"x\",\"y\"]}"
                        .formatted(desk));
        assertThat(api.get("/api/profiles/" + desk).body()).isEqualTo(replacedDesk.body());

        Result replacedItem = api.put("/api/listings/" + item, """
                {"id":999,"name":"Mic","description":"Changed","tags":["audio"],"ownerId":%d}""".formatted(newOwner));
        assertThat(replacedItem.status()).isEqualTo(200);
        assertThat(replacedItem.body().toString()).isEqualTo(
                "{\"id\":%d,\"name\":\"Mic\",\"description\":\"Changed\",\"tags\":[\"audio\"],\"ownerId\":%d}"
                        .formatted(item, newOwner));
        assertThat(api.get("/api/listings/" + item).body()).isEqualTo(replacedItem.body());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "/api/profiles | name        | \"Patched\"",
            "/api/profiles | email       | \"patched@example.test\"",
            "/api/profiles | description | \"Patched\"",
            "/api/profiles | tags        | [\"patched\"]",
            "/api/listings | name        | \"Patched\"",
            "/api/listings | description | \"Patched\"",
            "/api/listings | tags        | [\"patched\"]",
            "/api/listings | ownerId     | OTHER_DESK"})
    void patchChangesOneFieldAndPreservesTheRest(String route, String field, String value) {
        long desk = createDesk("a@example.test", "media");
        long otherDesk = createDesk("b@example.test", "tools");
        long item = api.post("/api/listings", camera(desk)).id();
        String path = route + "/" + (route.endsWith("profiles") ? desk : item);
        String json = value.replace("OTHER_DESK", String.valueOf(otherDesk));
        JsonNode before = api.get(path).body();

        Result patched = api.patch(path, "{\"%s\":%s}".formatted(field, json));

        assertThat(patched.status()).isEqualTo(200);
        JsonNode after = api.get(path).body();
        assertThat(after).isEqualTo(patched.body());
        for (String name : before.propertyNames()) {
            if (name.equals(field)) {
                assertThat(after.get(name).toString()).isEqualTo(json);
            } else {
                assertThat(after.get(name)).as(name).isEqualTo(before.get(name));
            }
        }
    }

    @Test
    void emptyPatchChangesNothing() {
        long desk = createDesk("a@example.test", "media");
        JsonNode before = api.get("/api/profiles/" + desk).body();
        assertThat(api.patch("/api/profiles/" + desk, "{}").status()).isEqualTo(200);
        assertThat(api.get("/api/profiles/" + desk).body()).isEqualTo(before);
    }

    // ---- 400 ----

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "/api/profiles | name", "/api/profiles | email", "/api/profiles | description", "/api/profiles | tags",
            "/api/listings | name", "/api/listings | description", "/api/listings | tags", "/api/listings | ownerId"})
    void missingAndNullFieldsAreRejected(String route, String field) {
        long desk = createDesk("a@example.test", "media");
        long item = api.post("/api/listings", camera(desk)).id();
        String path = route + "/" + (route.endsWith("profiles") ? desk : item);
        JsonNode before = api.get(path).body();
        String valid = route.endsWith("profiles") ? DESK : camera(desk);

        for (String body : List.of(without(valid, field), with(valid, field, "null"))) {
            assertThat(api.post(route, body).status()).as("POST " + body).isEqualTo(400);
            assertThat(api.put(path, body).status()).as("PUT " + body).isEqualTo(400);
        }
        assertThat(api.patch(path, "{\"%s\":null}".formatted(field)).status()).isEqualTo(400);
        assertThat(api.get(path).body()).isEqualTo(before);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "/api/profiles | name        | \"\"",
            "/api/profiles | name        | \"   \"",
            "/api/profiles | name        | \"\\u2003\"",
            "/api/profiles | name        | \"a\\u0000b\"",
            "/api/profiles | name        | \"a\\ud800\"",
            "/api/profiles | name        | {}",
            "/api/profiles | email       | \"not-an-email\"",
            "/api/profiles | email       | \"\"",
            "/api/profiles | email       | \" a@example.test\"",
            "/api/profiles | description | \" \"",
            "/api/profiles | name        | \" x \"",
            "/api/profiles | description | \" abcd \"",
            "/api/profiles | tags        | [\"a\",\"b\",\"c\",\"d\",\"e\",\"f\",\"g\",\"h\",\"i\",\"j\",\"k\"]",
            "/api/profiles | tags        | [\"ok\",\" \"]",
            "/api/profiles | tags        | [\"ok\",null]",
            "/api/profiles | tags        | \"media\"",
            "/api/listings | name        | \" \"",
            "/api/listings | description | \"\"",
            "/api/listings | ownerId     | 0",
            "/api/listings | ownerId     | -2",
            "/api/listings | ownerId     | \"1\"",
            "/api/listings | tags        | [12]",
            "/api/listings | name        | 123",
            "/api/listings | tags        | [null]",
            "/api/listings | ownerId     | \"abc\"",
            "/api/listings | ownerId     | 1.9",
            "/api/listings | ownerId     | 99999999999999999999"})
    void invalidValuesAreRejectedByEveryWrite(String route, String field, String value) {
        long desk = createDesk("a@example.test", "media");
        long item = api.post("/api/listings", camera(desk)).id();
        String path = route + "/" + (route.endsWith("profiles") ? desk : item);
        JsonNode before = api.get(path).body();
        String body = with(route.endsWith("profiles") ? DESK : camera(desk), field, value);

        assertThat(api.post(route, body).status()).as("POST").isEqualTo(400);
        assertThat(api.put(path, body).status()).as("PUT").isEqualTo(400);
        assertThat(api.patch(path, "{\"%s\":%s}".formatted(field, value)).status()).as("PATCH").isEqualTo(400);
        assertThat(api.get(path).body()).isEqualTo(before);
    }

    @ParameterizedTest
    @CsvSource({"name,100", "description,1000", "tags,40"})
    void lengthLimitsAreInclusive(String field, int max) {
        String quote = field.equals("tags") ? "[\"%s\"]" : "\"%s\"";
        assertThat(api.post("/api/profiles", with(DESK, field, quote.formatted("x".repeat(max + 1)))).status())
                .isEqualTo(400);
        assertThat(api.post("/api/profiles", with(DESK, field, quote.formatted("x".repeat(max)))).status())
                .isEqualTo(201);
    }

    @Test
    void malformedRequestsAreRejected() {
        for (String route : List.of("/api/profiles", "/api/listings")) {
            assertThat(api.post(route, "{\"name\":").status()).isEqualTo(400);
            assertThat(api.post(route, "").status()).isEqualTo(400);
            assertThat(api.post(route, "null").status()).isEqualTo(400);
            assertThat(api.get(route + "/abc").status()).isEqualTo(400);
            assertThat(api.get(route + "/search").status()).isEqualTo(400);
            assertThat(api.get(route + "/search?tag=").status()).isEqualTo(400);
            assertThat(api.get(route + "/search?tag=%20").status()).isEqualTo(400);
            assertThat(api.get(route + "/search?tag=a%00b").status()).isEqualTo(400);
        }
        assertThat(api.get("/api/listings/by-owner/abc").status()).isEqualTo(400);
    }

    @Test
    void validationErrorsNameTheField() {
        Result result = api.post("/api/profiles", with(DESK, "email", "\"nope\""));
        assertThat(result.status()).isEqualTo(400);
        assertThat(result.body().get("errors").size()).isEqualTo(1);
        assertThat(result.body().get("errors").get("email").asString()).isNotBlank();
    }

    // ---- 404 ----

    @Test
    void missingRecordsAndOwnersReturn404() {
        long desk = createDesk("a@example.test", "media");
        long item = api.post("/api/listings", camera(desk)).id();
        long missing = desk + 1_000_000;

        assertThat(List.of(
                api.get("/api/profiles/" + missing),
                api.put("/api/profiles/" + missing, with(DESK, "email", "\"new@example.test\"")),
                api.patch("/api/profiles/" + missing, "{\"name\":\"xx\"}"),
                api.get("/api/listings/" + missing + item),
                api.put("/api/listings/" + missing + item, camera(desk)),
                api.patch("/api/listings/" + missing + item, "{\"name\":\"xx\"}"),
                api.get("/api/listings/by-owner/" + missing),
                api.post("/api/listings", camera(missing)),
                api.put("/api/listings/" + item, camera(missing)),
                api.patch("/api/listings/" + item, "{\"ownerId\":%d}".formatted(missing))))
                .allSatisfy(result -> {
                    assertThat(result.status()).isEqualTo(404);
                    assertThat(result.body().get("message").asString()).contains("not found with id");
                });
        assertThat(api.get("/api/listings").body().get("content").size()).isEqualTo(1);
        assertThat(api.get("/api/listings/" + item).body().get("ownerId").asLong()).isEqualTo(desk);
    }

    // ---- 409 ----

    @Test
    void duplicateEmailIsAConflictInAnyCase() {
        createDesk("taken@example.test", "media");
        long other = createDesk("other@example.test", "media");
        String duplicate = with(DESK, "email", "\"TAKEN@Example.test\"");

        assertThat(api.post("/api/profiles", duplicate).status()).isEqualTo(409);
        assertThat(api.put("/api/profiles/" + other, duplicate).status()).isEqualTo(409);
        assertThat(api.patch("/api/profiles/" + other, "{\"email\":\"Taken@example.test\"}").status()).isEqualTo(409);
        assertThat(api.get("/api/profiles/" + other).body().get("email").asString()).isEqualTo("other@example.test");
        assertThat(api.get("/api/profiles").body().get("content").size()).isEqualTo(2);
    }

    @Test
    void aProfileMayKeepItsOwnEmail() {
        long desk = createDesk("media-desk@example.test", "media");
        assertThat(api.put("/api/profiles/" + desk, DESK).status()).isEqualTo(200);
        assertThat(api.patch("/api/profiles/" + desk, "{\"email\":\"MEDIA-DESK@example.test\"}").status()).isEqualTo(200);
    }

    @Test
    void simultaneousCreatesWithOneEmailLeaveOneProfile() throws Exception {
        List<Integer> statuses = inParallel(12, n -> api.post("/api/profiles", DESK));

        assertThat(statuses).containsOnly(201, 409);
        assertThat(statuses).filteredOn(status -> status == 201).hasSize(1);
        assertThat(api.get("/api/profiles").body().get("content").size()).isEqualTo(1);
    }

    @Test
    void simultaneousPatchesNeverFailWithAServerError() throws Exception {
        long desk = createDesk("a@example.test", "media");
        long item = api.post("/api/listings", camera(desk)).id();

        for (String path : List.of("/api/profiles/" + desk, "/api/listings/" + item)) {
            List<Integer> statuses = inParallel(12, n ->
                    api.patch(path, "{\"tags\":[\"shared\",\"tag-%d\"]}".formatted(n)));
            assertThat(statuses).isSubsetOf(200, 409).contains(200);
            List<String> tags = texts(api.get(path).body().get("tags"));
            assertThat(tags).hasSize(2).contains("shared");
        }
    }

    @Test
    void collectionsFilterBeforePagingAndKeepTotals() {
        long a = createDesk("a@example.test", "camera");
        long b = createDesk("b@example.test", "audio");
        long c = createDesk("c@example.test", "Camera");
        long one = api.post("/api/listings", camera(a)).id();
        long two = api.post("/api/listings", listing(b, "\"audio\"")).id();
        long three = api.post("/api/listings", camera(a)).id();
        checkPages("/api/profiles", List.of(a, b, c));
        checkPages("/api/profiles/search?tag=camera", List.of(a, c));
        checkPages("/api/listings", List.of(one, two, three));
        checkPages("/api/listings/search?tag=camera", List.of(one, three));
        checkPages("/api/listings/by-owner/" + a, List.of(one, three));
        checkPages("/api/listings/search?tag=other", List.of());
    }

    private void checkPages(String route, List<Long> expected) {
        String prefix = route + (route.contains("?") ? "&" : "?");
        Result defaults = api.get(route);
        assertThat(ids(defaults)).isEqualTo(expected);
        assertThat(defaults.body().get("size").asInt()).isEqualTo(10);
        assertThat(defaults.body().get("page").asInt()).isZero();
        for (int page = 0; page <= expected.size() + 1; page++) {
            Result result = api.get(prefix + "size=1&page=" + page);
            JsonNode body = result.body();
            assertThat(ids(result)).isEqualTo(expected.stream().skip(page).limit(1).toList());
            assertThat(body.get("page").asInt()).isEqualTo(page);
            assertThat(body.get("size").asInt()).isOne();
            assertThat(body.get("totalElements").asLong()).isEqualTo(expected.size());
            assertThat(body.get("totalPages").asInt()).isEqualTo(expected.size());
            assertThat(body.get("first").asBoolean()).isEqualTo(page == 0 || expected.isEmpty());
            assertThat(body.get("last").asBoolean()).isEqualTo(page >= expected.size() - 1);
        }
        Result distant = api.get(prefix + "page=2147483647&size=100");
        assertThat(ids(distant)).isEmpty();
        assertThat(distant.body().get("totalElements").asLong()).isEqualTo(expected.size());
        assertThat(distant.body().get("last").asBoolean()).isTrue();
        for (String param : List.of("size=0", "size=101", "page=-1", "page=abc")) {
            assertInvalid(api.get(prefix + param), param.split("=")[0]);
        }
    }

    @Test
    void errorsIdentifyInvalidParametersAndFields() {
        for (String path : List.of("/api/profiles", "/api/listings")) {
            assertInvalid(api.get(path + "/0"), "id");
            assertInvalid(api.get(path + "/search"), "tag");
            assertInvalid(api.get(path + "/search?tag=" + "a".repeat(41)), "tag");
            assertInvalid(api.patch(path + "/1", "{\"name\":null}"), "name");
            assertInvalid(api.put(path + "/1", "{}"), "description");
            assertInvalid(api.patch(path + "/1", "{\"tags\":[\" \" ]}"), "tags[0]");
            assertThat(api.send("DELETE", path, null, "application/json").status()).isEqualTo(405);
            assertThat(api.send("POST", path, "text", "text/plain").status()).isEqualTo(415);
        }
        assertInvalid(api.get("/api/listings/by-owner/-1"), "ownerId");
    }

    private void assertInvalid(Result result, String field) {
        assertThat(result.status()).as(result.raw().body()).isEqualTo(400);
        assertThat(result.body().get("status").asInt()).isEqualTo(400);
        assertThat(result.body().get("path").asString()).isEqualTo(result.raw().uri().getPath());
        assertThat(result.body().get("errors").propertyNames()).contains(field);
    }

    @Test
    void patchClearsTagsAndValidatesAfterTrimming() {
        long desk = createDesk("a@example.test", "camera");
        long item = api.post("/api/listings", camera(desk)).id();
        for (String path : List.of("/api/profiles/" + desk, "/api/listings/" + item)) {
            String name = "x".repeat(100);
            Result updated = api.patch(path, "{\"tags\":[],\"name\":\" " + name + " \"}");
            assertThat(updated.status()).isEqualTo(200);
            assertThat(updated.body().get("name").asString()).isEqualTo(name);
            assertThat(updated.body().get("tags").size()).isZero();
            assertThat(api.patch(path, "{}").body()).isEqualTo(updated.body());
        }
    }

    // ---- Helpers ----

    private List<Integer> inParallel(int count, IntFunction<Result> request) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(count);
        try {
            CountDownLatch start = new CountDownLatch(1);
            List<Future<Integer>> pending = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                int n = i;
                pending.add(pool.submit(() -> {
                    start.await();
                    return request.apply(n).status();
                }));
            }
            start.countDown();
            List<Integer> statuses = new ArrayList<>();
            for (Future<Integer> future : pending) {
                statuses.add(future.get());
            }
            return statuses;
        } finally {
            pool.shutdownNow();
        }
    }

    private long createDeskWithoutListings() {
        return createDesk("empty@example.test", "media");
    }

    private long createDesk(String email, String tag) {
        Result created = api.post("/api/profiles",
                with(with(DESK, "email", "\"" + email + "\""), "tags", "[\"" + tag + "\"]"));
        assertThat(created.status()).isEqualTo(201);
        return created.id();
    }

    private static String camera(long ownerId) {
        return listing(ownerId, "\"camera\"");
    }

    private static String listing(long ownerId, String tags) {
        return """
                {"name":"Camera CAM-014","description":"Mirrorless camera kit with battery and bag",
                 "tags":[%s],"ownerId":%d}""".formatted(tags, ownerId);
    }

    private static final String VALUE = "(\\[[^]]*]|\"[^\"]*\"|\\d+)";

    /** Replaces one field's raw JSON value. */
    private static String with(String json, String field, String value) {
        String changed = json.replaceFirst("\"" + field + "\":" + VALUE,
                java.util.regex.Matcher.quoteReplacement("\"" + field + "\":" + value));
        assertThat(changed).contains("\"" + field + "\":" + value);
        return changed;
    }

    private static String without(String json, String field) {
        String changed = with(json, field, "0").replaceFirst("\"" + field + "\":0,?\\s*", "")
                .replaceFirst(",\\s*}", "}");
        assertThat(changed).doesNotContain("\"" + field + "\"");
        return changed;
    }

    private static List<Long> ids(Result result) {
        assertThat(result.status()).isEqualTo(200);
        List<Long> ids = new ArrayList<>();
        result.body().get("content").forEach(node -> ids.add(node.get("id").asLong()));
        return ids;
    }

    private static List<String> texts(JsonNode array) {
        List<String> texts = new ArrayList<>();
        array.forEach(node -> texts.add(node.asString()));
        return texts;
    }
}
