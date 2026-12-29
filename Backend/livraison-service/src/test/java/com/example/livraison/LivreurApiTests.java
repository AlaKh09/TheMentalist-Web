package com.example.livraison;

import com.example.livraison.client.UserClient;
import com.example.livraison.dto.UserResponse;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import java.util.List;
import com.example.livraison.controller.ApiExceptionHandler;
import com.example.livraison.controller.LivreurController;
import com.example.livraison.dto.LivreurRequest;
import com.example.livraison.entity.Livreur;
import com.example.livraison.entity.TypeVehicule;
import com.example.livraison.repository.LivreurRepository;
import com.example.livraison.service.LivreurService;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.http.MediaType.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class LivreurApiTests {
    private final LivreurRepository repository = mock(LivreurRepository.class);
    private final UserClient users = mock(UserClient.class);
    private final LivreurService service = new LivreurService(repository, null, null, users);

    private JwtAuthenticationToken principal(String role) {
        var jwt = Jwt.withTokenValue("test").header("alg", "RS256").subject("test-user").build();
        return new JwtAuthenticationToken(jwt, List.of(new SimpleGrantedAuthority("ROLE_" + role)));
    }

    @Test void rejetteLesCorpsInvalidesAvantEcriture() throws Exception {
        var mvc = MockMvcBuilders.standaloneSetup(new LivreurController(service))
                .setControllerAdvice(new ApiExceptionHandler()).build();
        for (String json : new String[]{"{}", """
                {"clientid":5,"typeVehicule":"MOTO","disponible":true,"latitude":91,"longitude":181}
                """, """
                {"clientid":5,"typeVehicule":"FUSEE","disponible":true,"latitude":0,"longitude":0}
                """}) {
            mvc.perform(post("/api/livreurs").header("Authorization", "Bearer test")
                    .contentType(APPLICATION_JSON).content(json))
                    .andExpect(status().isBadRequest()).andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.status").value(400));
        }
        verifyNoInteractions(repository);
    }

    @Test void conserveLeContratEtLesCodesHttp() throws Exception {
        var mvc = MockMvcBuilders.standaloneSetup(new LivreurController(service))
                .setControllerAdvice(new ApiExceptionHandler()).build();
        when(repository.saveAndFlush(any(Livreur.class))).thenAnswer(i -> {
            Livreur l = i.getArgument(0);
            l.setId(3L);
            return l;
        });
        mvc.perform(post("/api/livreurs").header("Authorization", "Bearer test")
                .contentType(APPLICATION_JSON).content("""
                {"clientid":5,"typeVehicule":"MOTO","disponible":true,"latitude":36.8,"longitude":10.1}
                """)).andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.clientid").value(5)).andExpect(jsonPath("$.statutDisponibilite").value("DISPONIBLE"));
        mvc.perform(get("/api/livreurs/999").principal(principal("ADMIN"))).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
        mvc.perform(get("/api/livreurs/0").principal(principal("ADMIN"))).andExpect(status().isBadRequest());
    }

    @Test void refuseUnCompteDejaLieEnCreationEtModification() {
        Livreur autre = new Livreur();
        autre.setId(4L);
        when(repository.findByClientid(5L)).thenReturn(Optional.of(autre));
        when(repository.findById(1L)).thenReturn(Optional.of(new Livreur()));
        var demande = new LivreurRequest(5L, TypeVehicule.MOTO, false, 0.0, 0.0);
        for (Long id : new Long[]{null, 1L}) {
            var ex = assertThrows(ResponseStatusException.class, () -> service.enregistrer(id, demande, "test"));
            assertEquals(409, ex.getStatusCode().value());
        }
        verify(repository, never()).saveAndFlush(any());
    }

    @Test void unLivreurNePeutLireQueSaFiche() throws Exception {
        var mvc = MockMvcBuilders.standaloneSetup(new LivreurController(service))
                .setControllerAdvice(new ApiExceptionHandler()).build();
        var fiche = new Livreur();
        fiche.setId(1L);
        fiche.setClientid(5L);
        when(users.getCurrentUser("Bearer test")).thenReturn(new UserResponse(5L, null, null, null, "LIVREUR", null));
        when(repository.findByClientid(5L)).thenReturn(Optional.of(fiche));
        var livreur = principal("LIVREUR");
        mvc.perform(get("/api/livreurs/1").principal(livreur)).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
        mvc.perform(get("/api/livreurs/5").principal(livreur)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.latitude").doesNotExist());
        verify(repository, never()).findById(anyLong());
    }

    @Test void adminPeutConsulterUneAutreFicheSansAppelUser() {
        var fiche = new Livreur();
        fiche.setId(3L);
        when(repository.findById(3L)).thenReturn(Optional.of(fiche));
        assertEquals(3L, service.getLivreurById(3L, principal("ADMIN")).id());
        verifyNoInteractions(users);
    }

    @Test void compteNonLieOuRoleNonAutoriseRefuse() {
        when(users.getCurrentUser("Bearer test")).thenReturn(new UserResponse(7L, null, null, null, "LIVREUR", null));
        for (String role : List.of("LIVREUR", "CLIENT")) {
            var ex = assertThrows(ResponseStatusException.class, () -> service.getLivreurById(1L, principal(role)));
            assertEquals(403, ex.getStatusCode().value());
        }
        verify(repository, never()).findById(anyLong());
    }
}
