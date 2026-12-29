package tn.zynix.paiement;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import tn.zynix.paiement.Model.Compensation;
import tn.zynix.paiement.Model.Paiement;
import tn.zynix.paiement.Model.StatutPaiement;
import tn.zynix.paiement.Repository.CompensationRepository;
import tn.zynix.paiement.Repository.PaiementRepository;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.mongo.MongoAutoConfiguration," +
                "org.springframework.boot.autoconfigure.data.mongo.MongoDataAutoConfiguration," +
                "org.springframework.boot.autoconfigure.data.mongo.MongoRepositoriesAutoConfiguration"
})
@AutoConfigureMockMvc
class PaiementApplicationTests {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @MockBean JwtDecoder decoder;
    @MockBean PaiementRepository paiements;
    @MockBean CompensationRepository compensations;
    @MockBean RabbitTemplate rabbit;

    private static HttpServer commande;

    @DynamicPropertySource
    static void commandeUrl(DynamicPropertyRegistry registry) throws IOException {
        commande = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        commande.createContext("/api/commandes/42", exchange -> {
            try (exchange) {
                if (!"Bearer test".equals(exchange.getRequestHeaders().getFirst("Authorization"))) {
                    exchange.sendResponseHeaders(401, -1);
                    return;
                }
                byte[] body = """
                        {"id":42,"clientId":7,"montantTotal":13.75,"modePaiement":"ESPECES",
                         "statut":"CREEE","lignes":[]}
                        """.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
            }
        });
        commande.createContext("/api/User/me", exchange -> {
            try (exchange) {
                if (!"Bearer test".equals(exchange.getRequestHeaders().getFirst("Authorization"))) {
                    exchange.sendResponseHeaders(401, -1);
                    return;
                }
                byte[] body = "{\"iduser\":7,\"nom\":\"Test\"}".getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
            }
        });
        commande.createContext("/api/commandes/43", exchange -> {
            try (exchange) {
                byte[] body = """
                        {"id":43,"clientId":7,"montantTotal":15,"modePaiement":"EN_LIGNE_SIMULE","statut":"CREEE"}
                        """.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
            }
        });
        commande.start();
        registry.add("spring.cloud.openfeign.client.config.user-service.url",
                () -> "http://127.0.0.1:" + commande.getAddress().getPort());
        registry.add("spring.cloud.openfeign.client.config.commande-service.url",
                () -> "http://127.0.0.1:" + commande.getAddress().getPort());
    }

    @AfterAll
    static void stopServer() {
        if (commande != null) commande.stop(0);
    }

    private void login(String role) {
        when(decoder.decode("test")).thenReturn(Jwt.withTokenValue("test").header("alg", "RS256")
                .subject("user").claim("realm_access", Map.of("roles", List.of(role))).build());
        when(paiements.save(any(Paiement.class))).thenAnswer(call -> call.getArgument(0));
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = {"CLIENT", "SYSTEM", "LIVREUR", "RESTAURATEUR"})
    void standaloneCompensationWritesRequireAdmin(String role) throws Exception {
        login(role);
        String base = "/api/paiements/compensations";
        if (!"CLIENT".equals(role)) {
            mvc.perform(get(base + "/all").header("Authorization", "Bearer test")).andExpect(status().isForbidden());
            mvc.perform(get(base + "/c").header("Authorization", "Bearer test")).andExpect(status().isForbidden());
        }
        for (var request : List.of(post(base + "/ajouter"),
                put(base + "/modifier/c"), patch(base + "/modifier/c"), delete(base + "/supprimer/c"))) {
            mvc.perform(request.header("Authorization", "Bearer test").contentType("application/json")
                            .content("""
                                    {"clientId":7,"montant":10,"role":"ADMIN"}
                                    """))
                    .andExpect(status().isForbidden());
        }
        verifyNoInteractions(compensations, rabbit);
    }

    @Test
    void clientReadsOnlyOwnStandaloneCompensations() throws Exception {
        String base = "/api/paiements/compensations";
        mvc.perform(get(base + "/all")).andExpect(status().isUnauthorized());
        login("CLIENT");
        Compensation own = new Compensation("mine", 7L, 10, "Test", null);
        when(compensations.findByClientId(7L)).thenReturn(List.of(own));
        when(compensations.findByIdAndClientId("mine", 7L)).thenReturn(Optional.of(own));
        mvc.perform(get(base + "/all?clientId=99").header("Authorization", "Bearer test"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].clientId").value(7));
        mvc.perform(get(base + "/mine").header("Authorization", "Bearer test"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value("mine"));
        mvc.perform(get(base + "/other").header("Authorization", "Bearer test"))
                .andExpect(status().isNotFound());
        verify(compensations).findByIdAndClientId("other", 7L);
        verify(compensations, never()).findAll();
        verify(compensations, never()).findById(anyString());
    }

    @Test
    void clientReadsOnlyOwnLinkedRefunds() throws Exception {
        login("CLIENT");
        Paiement p = new Paiement();
        p.setClientId(7L);
        p.setCompensation(new Compensation("c", 7L, 10, "Test", null));
        when(paiements.findById("p")).thenReturn(Optional.of(p));
        mvc.perform(get("/api/paiements/p/compensations").header("Authorization", "Bearer test"))
                .andExpect(status().isOk());
        p.setClientId(99L);
        mvc.perform(get("/api/paiements/p/compensations").header("Authorization", "Bearer test"))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/paiements/p").header("Authorization", "Bearer test"))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/paiements?clientId=99").header("Authorization", "Bearer test"))
                .andExpect(status().isOk());
        verify(paiements).findByClientId(7L);
    }

    @Test
    void adminManagesStandaloneCompensations() throws Exception {
        String base = "/api/paiements/compensations";
        login("ADMIN");
        Compensation c = new Compensation("c", 7L, 10, "Test", null);
        when(compensations.findAll()).thenReturn(List.of(c));
        when(compensations.findById("c")).thenReturn(Optional.of(c));
        when(compensations.insert(any(Compensation.class))).thenAnswer(call -> call.getArgument(0));
        mvc.perform(post(base + "/ajouter").header("Authorization", "Bearer test")
                        .contentType("application/json").content("{\"montant\":10}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post(base + "/ajouter").header("Authorization", "Bearer test")
                        .contentType("application/json").content("{\"clientId\":109,\"montant\":10}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.clientId").value(109));
        mvc.perform(get(base + "/all").header("Authorization", "Bearer test"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value("c"));
        mvc.perform(get(base + "/c").header("Authorization", "Bearer test"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value("c"));
        when(compensations.save(any(Compensation.class))).thenAnswer(call -> call.getArgument(0));
        mvc.perform(put(base + "/modifier/c").header("Authorization", "Bearer test")
                        .contentType("application/json").content("""
                                {"clientId":7,"montant":15,"motif":"Test"}
                                """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.montant").value(15));
        mvc.perform(patch(base + "/modifier/c").header("Authorization", "Bearer test")
                        .contentType("application/json").content("{\"motif\":\"Retard\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.motif").value("Retard"))
                .andExpect(jsonPath("$.montant").value(15)).andExpect(jsonPath("$.clientId").value(7));
        for (String invalid : List.of("{}", "{\"montant\":-5}", "{\"clientId\":0}")) {
            mvc.perform(patch(base + "/modifier/c").header("Authorization", "Bearer test")
                            .contentType("application/json").content(invalid))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(delete(base + "/supprimer/c").header("Authorization", "Bearer test"))
                .andExpect(status().isNoContent());
        verify(compensations).delete(c);
        verify(compensations, times(2)).save(c);
        verifyNoInteractions(rabbit);
    }

    @Test
    void requiresLoginAndForwardsTokenToCommande() throws Exception {
        mvc.perform(get("/api/paiements")).andExpect(status().isUnauthorized());
        login("CLIENT");
        mvc.perform(post("/api/paiements").header("Authorization", "Bearer test")
                        .contentType("application/json").content("""
                                {"commandeId":42,"clientId":999,"montant":1}
                                """))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.clientId").value(7))
                .andExpect(jsonPath("$.montant").value(13.75)).andExpect(jsonPath("$.type").value("ESPECES"));
        mvc.perform(delete("/api/paiements/p").header("Authorization", "Bearer test"))
                .andExpect(status().isForbidden());
    }

    @Test
    void confirmationAndRefundPublishJson() throws Exception {
        login("ADMIN");
        Paiement p = new Paiement();
        p.setCommandeId(42L);
        p.setId("p");
        p.setClientId(7L);
        p.setMontant(13.75);
        p.setStatut(StatutPaiement.EN_ATTENTE);
        when(paiements.findById("p")).thenReturn(Optional.of(p));
        mvc.perform(post("/api/paiements/p/confirmation").header("Authorization", "Bearer test"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/paiements/p/confirmation").header("Authorization", "Bearer test"))
                .andExpect(status().isConflict());
        assertEvent("paiement.accepte", "statut", "ACCEPTE");
        mvc.perform(post("/api/paiements/p/compensations").header("Authorization", "Bearer test")
                .contentType("application/json").content("{}")).andExpect(status().isCreated());
        assertEvent("paiement.rembourse", "clientId", "7");
    }

    @Test
    void simulationVerifieProprietaireModeEtMontant() throws Exception {
        login("CLIENT");
        Paiement p = new Paiement();
        p.setId("p");
        p.setClientId(8L);
        p.setCommandeId(43L);
        p.setStatut(StatutPaiement.EN_ATTENTE);
        p.setType(tn.zynix.paiement.Model.ModePaiement.ESPECES);
        when(paiements.findById("p")).thenReturn(Optional.of(p));
        String route = "/api/paiements/p/simulation";
        mvc.perform(post("/api/paiements/p/confirmation").header("Authorization", "Bearer test"))
                .andExpect(status().isForbidden());
        mvc.perform(carte()).andExpect(status().isNotFound());
        p.setClientId(7L);
        mvc.perform(carte()).andExpect(status().isConflict());
        p.setType(tn.zynix.paiement.Model.ModePaiement.EN_LIGNE_SIMULE);
        mvc.perform(carte()).andExpect(status().isConflict());
        verifyNoInteractions(rabbit);
        p.setMontant(15);
        when(paiements.existsByClientIdAndDateVerificationIsNotNull(7L)).thenReturn(true);
        when(paiements.soumettreCarte(eq("p"), eq(7L), eq(43L), eq(15d), eq(StatutPaiement.ACCEPTE), anyString(), any())).thenReturn(1L);
        mvc.perform(carte()).andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("ACCEPTE"));
        mvc.perform(carte()).andExpect(status().isConflict());
        assertEvent("paiement.accepte", "statut", "ACCEPTE", 43L, 15);
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder carte() {
        return post("/api/paiements/p/simulation").header("Authorization", "Bearer test")
                .contentType("application/json").content("{\"jeton\":\"test_4242\"}");
    }

    @Test
    void premierPaiementAttendPuisRefusNouvelEssaiEtValidation() throws Exception {
        login("CLIENT");
        Paiement p = new Paiement();
        p.setId("p");
        p.setCommandeId(43L);
        p.setClientId(7L);
        p.setMontant(15);
        p.setType(tn.zynix.paiement.Model.ModePaiement.EN_LIGNE_SIMULE);
        p.setStatut(StatutPaiement.EN_ATTENTE);
        when(paiements.findById("p")).thenReturn(Optional.of(p));
        when(paiements.soumettreCarte(eq("p"), eq(7L), eq(43L), eq(15d), eq(StatutPaiement.EN_ATTENTE), anyString(), any())).thenReturn(1L);
        when(paiements.examinerCarte(eq("p"), eq(7L), eq(43L), eq(15d), any(), any())).thenReturn(1L);
        mvc.perform(carte().content("{}")).andExpect(status().isBadRequest());
        mvc.perform(carte()).andExpect(status().isOk()).andExpect(jsonPath("$.statut").value("EN_ATTENTE"));
        mvc.perform(carte()).andExpect(status().isConflict());
        String route = "/api/paiements/p/";
        mvc.perform(post(route+"refus").header("Authorization","Bearer test")).andExpect(status().isForbidden());
        verifyNoInteractions(rabbit);
        login("ADMIN");
        mvc.perform(post(route+"refus").header("Authorization","Bearer test")).andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("REFUSE"));
        assertEvent("paiement.refuse","motif","SIMULATION_REESSAYABLE",43L,15);
        assertThat(p.getDateVerification()).isNull();
        login("CLIENT");
        mvc.perform(carte()).andExpect(status().isOk()).andExpect(jsonPath("$.statut").value("EN_ATTENTE"));
        login("ADMIN");
        mvc.perform(post(route+"confirmation").header("Authorization","Bearer test")).andExpect(status().isOk())
                .andExpect(jsonPath("$.dateVerification").isNotEmpty());
        mvc.perform(post(route+"confirmation").header("Authorization","Bearer test")).andExpect(status().isConflict());
        assertEvent("paiement.accepte", "statut", "ACCEPTE", 43L, 15);
    }

    private void assertEvent(String key, String field, String value) throws IOException {
        assertEvent(key, field, value, 42L, 13.75);
    }

    private void assertEvent(String key, String field, String value, long commandeId, double montant) throws IOException {
        var message = ArgumentCaptor.forClass(Message.class);
        verify(rabbit).send(eq("foodexpress.events"), eq(key), message.capture());
        assertThat(message.getValue().getMessageProperties().getContentType()).isEqualTo("application/json");
        var body = mapper.readTree(message.getValue().getBody());
        assertThat(body.path("commandeId").asLong()).isEqualTo(commandeId);
        assertThat(body.path("montant").asDouble()).isEqualTo(montant);
        assertThat(body.path(field).asText()).isEqualTo(value);
    }

    @Test
    void adminListsReadsUpdatesAndDeletesPaymentsAndReadsRefund() throws Exception {
        login("ADMIN");
        Paiement p = new Paiement();
        p.setId("p");
        p.setClientId(7L);
        p.setCommandeId(42L);
        p.setStatut(StatutPaiement.EN_ATTENTE);
        when(paiements.findById("p")).thenReturn(Optional.of(p));
        when(paiements.findAll()).thenReturn(List.of(p));
        String base = "/api/paiements";
        mvc.perform(get(base).header("Authorization", "Bearer test"))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value("p"));
        mvc.perform(get(base+"/p").header("Authorization", "Bearer test"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.id").value("p"));
        mvc.perform(put(base+"/p").header("Authorization", "Bearer test")
            .contentType("application/json").content("{\"montant\":12}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.montant").value(12));
        p.setCompensation(new Compensation("c",7L,12,"Test",null));
        mvc.perform(get(base+"/p/compensations").header("Authorization", "Bearer test"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.id").value("c"));
        mvc.perform(delete(base+"/p").header("Authorization", "Bearer test"))
            .andExpect(status().isConflict());
        when(paiements.deleteByIdAndCompensationIsNullAndDateVerificationIsNull("other")).thenReturn(1L);
        mvc.perform(delete(base+"/other").header("Authorization", "Bearer test"))
            .andExpect(status().isNoContent());
        verify(paiements).deleteByIdAndCompensationIsNullAndDateVerificationIsNull("p");
    }
}
