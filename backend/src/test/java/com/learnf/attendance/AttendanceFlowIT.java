package com.learnf.attendance;

import com.fasterxml.jackson.databind.*;
import com.learnf.attendance.dto.Models.*;
import com.learnf.attendance.exception.ApiException;
import com.learnf.attendance.service.AttendanceService;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.*;
import org.springframework.test.web.servlet.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Uses a dedicated, disposable PostgreSQL database; never point TEST_DB_URL at shared data. */
@SpringBootTest
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named="TEST_DB_URL",matches=".+")
@TestPropertySource(properties={"app.qr-secret=integration-test-signing-secret-at-least-32-bytes","app.trainer-pin=2468"})
class AttendanceFlowIT {
    @DynamicPropertySource static void database(DynamicPropertyRegistry properties) {
        properties.add("spring.datasource.url",()->System.getenv("TEST_DB_URL"));
        properties.add("spring.datasource.username",()->System.getenv().getOrDefault("TEST_DB_USERNAME","learnf"));
        properties.add("spring.datasource.password",()->System.getenv().getOrDefault("TEST_DB_PASSWORD",""));
    }
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired JdbcTemplate jdbc;
    @Autowired AttendanceService service;
    private MockHttpSession trainer;
    private String csrf;
    @BeforeEach void setup() throws Exception {
        jdbc.execute("TRUNCATE TABLE attendance, training_sessions, learners RESTART IDENTITY CASCADE");
        var result=mvc.perform(post("/api/trainer/verify").contentType("application/json").content("{\"pin\":\"2468\"}")).andExpect(status().isOk()).andReturn();
        trainer=(MockHttpSession)result.getRequest().getSession();
        csrf=body(result).path("data").path("csrfToken").asText();
    }
    @Test void fullApiFlowDuplicateClosureAndHistory() throws Exception {
        mvc.perform(get("/api/sessions/active")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/sessions").session(trainer).contentType("application/json").content(sessionInput())).andExpect(status().isForbidden());
        var created=mvc.perform(post("/api/sessions").session(trainer).header("X-CSRF-Token",csrf).contentType("application/json").content(sessionInput())).andExpect(status().isCreated()).andReturn();
        String id=body(created).path("data").path("sessionId").asText();
        mvc.perform(get("/api/sessions/active").session(trainer)).andExpect(jsonPath("$.data.sessionId").value(id));
        var qr=mvc.perform(get("/api/sessions/"+id+"/qr").session(trainer)).andExpect(status().isOk()).andReturn();
        String token=body(qr).path("data").path("token").asText();
        assertTrue(body(qr).path("data").path("qrImageDataUrl").asText().startsWith("data:image/png;base64,"));
        identify(" demo-001 ","Alex Morgan");
        String scan=mapper.writeValueAsString(new ScanAttendance(token,"DeMo-001","Alex Morgan"));
        mvc.perform(post("/api/attendance/scan").contentType("application/json").content(scan))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.data.creditedMinutes").value(60)).andExpect(jsonPath("$.data.creditedHours").value(1));
        mvc.perform(post("/api/attendance/scan").contentType("application/json").content(scan))
            .andExpect(status().isConflict()).andExpect(jsonPath("$.error.code").value("ALREADY_RECORDED"));
        mvc.perform(get("/api/learners/demo-001/history")).andExpect(status().isOk())
            .andExpect(jsonPath("$.data.totalSessions").value(1)).andExpect(jsonPath("$.data.totalHours").value(1))
            .andExpect(jsonPath("$.data.records[0].sessionName").value("Introduction to Spring Boot"));
        mvc.perform(get("/api/sessions/"+id+"/attendance").session(trainer)).andExpect(jsonPath("$.data.records.length()").value(1));
        mvc.perform(post("/api/sessions/"+id+"/end").session(trainer).header("X-CSRF-Token",csrf)).andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("COMPLETED"));
        mvc.perform(post("/api/attendance/scan").contentType("application/json").content(scan)).andExpect(status().isGone()).andExpect(jsonPath("$.error.code").value("SESSION_ENDED"));
        mvc.perform(get("/api/sessions/"+id+"/qr").session(trainer)).andExpect(status().isGone());
        mvc.perform(get("/api/learners/DEMO-001/history")).andExpect(jsonPath("$.data.totalMinutes").value(60));
        mvc.perform(post("/api/sessions").session(trainer).header("X-CSRF-Token",csrf).contentType("application/json").content(sessionInput())).andExpect(status().isCreated());
        assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM attendance",Integer.class));
    }
    @Test void sessionOwnershipAndOriginAndInputValidation() throws Exception {
        var session=service.create(new CreateSession("Taylor Reed","Test session",45));
        mvc.perform(get("/api/sessions/"+session.sessionId()+"/qr").session(trainer)).andExpect(status().isForbidden());
        mvc.perform(post("/api/trainer/verify").contentType("application/json").header("Origin","https://evil.example").content("{\"pin\":\"2468\"}")).andExpect(status().isForbidden());
        mvc.perform(post("/api/trainer/verify").contentType("application/json").content("{\"pin\":\"wrong\"}")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/learners").contentType("application/json").content("{\"employeeId\":\"\",\"learnerName\":\"\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/attendance/scan").contentType("application/json").content("{\"token\":\"bad\",\"employeeId\":\"DEMO-001\",\"learnerName\":\"Alex Morgan\"}")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.error.code").value("INVALID_QR"));
    }
    @Test void concurrentDuplicateScansAwardCreditOnce() throws Exception {
        var session=service.create(new CreateSession("Taylor Reed","Concurrent scans",60));
        service.identify(new IdentifyLearner(" demo-002 ","Jordan Blake"));
        String token=service.qr(session.sessionId()).token();
        var input=new ScanAttendance(token,"DEMO-002","Jordan Blake");
        List<String> outcomes=parallel(12,()->{
            try { service.scan(input); return "CREATED"; }
            catch(ApiException e) { return e.code; }
        });
        assertEquals(1,outcomes.stream().filter("CREATED"::equals).count());
        assertEquals(11,outcomes.stream().filter("ALREADY_RECORDED"::equals).count());
        assertEquals(60,service.history("demo-002").totalMinutes());
        assertEquals(1,service.sessionAttendance(session.sessionId()).records().size());
    }
    @Test void sameTokenSupportsManyDistinctLearners() throws Exception {
        var session=service.create(new CreateSession("Taylor Reed","Shared QR",90));
        for(int i=0;i<10;i++) service.identify(new IdentifyLearner("DEMO-"+i,"Learner "+i));
        String token=service.qr(session.sessionId()).token();
        try(var pool=Executors.newFixedThreadPool(10)) {
            List<Callable<ScanResult>> jobs=new ArrayList<>();
            for(int i=0;i<10;i++) { final int index=i; jobs.add(()->service.scan(new ScanAttendance(token,"DEMO-"+index,"Learner "+index))); }
            for(Future<ScanResult> result:pool.invokeAll(jobs)) assertEquals(90,result.get(20,TimeUnit.SECONDS).creditedMinutes());
        }
        assertEquals(10,service.sessionAttendance(session.sessionId()).records().size());
    }
    @Test void concurrentSessionClosureIsConsistent() throws Exception {
        var session=service.create(new CreateSession("Taylor Reed","Closing race",60));
        service.identify(new IdentifyLearner("RACE-1","Casey Jordan"));
        String token=service.qr(session.sessionId()).token();
        var start=new CountDownLatch(1);
        try(var pool=Executors.newFixedThreadPool(2)) {
            var scan=pool.submit(()->{ start.await(); try { service.scan(new ScanAttendance(token,"RACE-1","Casey Jordan")); return "CREATED"; } catch(ApiException e) { return e.code; } });
            var end=pool.submit(()->{ start.await(); return service.end(session.sessionId()); });
            start.countDown();
            String outcome=scan.get(20,TimeUnit.SECONDS);
            assertEquals("COMPLETED",end.get(20,TimeUnit.SECONDS).status());
            assertTrue(Set.of("CREATED","SESSION_ENDED").contains(outcome));
            assertEquals(outcome.equals("CREATED") ? 60 : 0,service.history("RACE-1").totalMinutes());
            assertEquals("SESSION_ENDED",assertThrows(ApiException.class,()->service.scan(new ScanAttendance(token,"RACE-1","Casey Jordan"))).code);
        }
    }
    @Test void frontendDeepLinksForwardToReactWithoutInterceptingApi() throws Exception {
        for(String path:List.of("/trainer","/trainer/sessions","/trainer/attendance","/learner","/learner/check-in","/learner/my-learning")) {
            mvc.perform(get(path)).andExpect(status().isOk()).andExpect(forwardedUrl("/index.html"));
        }
        mvc.perform(get("/api/trainer/verify")).andExpect(status().isOk()).andExpect(jsonPath("$.data.verified").value(false));
    }
    private List<String> parallel(int count,Callable<String> work) throws Exception {
        try(var pool=Executors.newFixedThreadPool(count)) {
            List<Callable<String>> jobs=new ArrayList<>(); for(int i=0;i<count;i++) jobs.add(work);
            List<String> outcomes=new ArrayList<>(); for(Future<String> result:pool.invokeAll(jobs)) outcomes.add(result.get(20,TimeUnit.SECONDS)); return outcomes;
        }
    }
    private void identify(String id,String name) throws Exception {
        mvc.perform(post("/api/learners").contentType("application/json").content(mapper.writeValueAsString(new IdentifyLearner(id,name)))).andExpect(status().isOk());
    }
    private JsonNode body(MvcResult result) throws Exception { return mapper.readTree(result.getResponse().getContentAsString()); }
    private String sessionInput() { return "{\"trainerName\":\"Taylor Reed\",\"sessionName\":\"Introduction to Spring Boot\",\"durationMinutes\":60}"; }
}
