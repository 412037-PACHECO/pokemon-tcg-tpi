package com.tpi.pokemontcg;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class PokemonTcgApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void contextLoads() {
    }

    @Test
    void healthEndpointReturnsUp() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void cardSyncAndSearchEndpointsUseLocalCacheSeed() throws Exception {
        mockMvc.perform(post("/api/v1/cards/sync"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.fetched").value(5));

        mockMvc.perform(get("/api/v1/cards").param("name", "Froakie"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cards[0].id").value("xy1-12"));
    }

    @Test
    void deckAndGameRestEndpointsSupportMvpFlowAndLog() throws Exception {
        mockMvc.perform(post("/api/v1/cards/sync"))
                .andExpect(status().isAccepted());
        UUID p1 = UUID.randomUUID();
        UUID p2 = UUID.randomUUID();

        String p1DeckId = mockMvc.perform(post("/api/v1/players/{playerId}/decks", p1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"P1 Water","cards":[{"cardId":"xy1-12","quantity":4},{"cardId":"xy1-129","quantity":56}]}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.valid").value(true))
                .andReturn().getResponse().getContentAsString().replaceAll(".*\\\"id\\\":\\\"([^\\\"]+)\\\".*", "$1");
        String p2DeckId = mockMvc.perform(post("/api/v1/players/{playerId}/decks", p2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"P2 Water","cards":[{"cardId":"xy1-12","quantity":4},{"cardId":"xy1-129","quantity":56}]}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.valid").value(true))
                .andReturn().getResponse().getContentAsString().replaceAll(".*\\\"id\\\":\\\"([^\\\"]+)\\\".*", "$1");

        mockMvc.perform(post("/api/v1/players/{playerId}/decks/{deckId}/validate", p1, p1DeckId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true));

        String gameId = mockMvc.perform(post("/api/v1/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"playerId\":\"" + p1 + "\",\"deckId\":\"" + p1DeckId + "\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString().replaceAll(".*\\\"gameId\\\":\\\"([^\\\"]+)\\\".*", "$1");

        mockMvc.perform(post("/api/v1/games/{gameId}/join", gameId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"playerId\":\"" + p2 + "\",\"deckId\":\"" + p2DeckId + "\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/games/{gameId}/state", gameId).param("viewerId", p1.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gameId").value(gameId));
        mockMvc.perform(get("/api/v1/games/{gameId}/log", gameId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries[0].actionType").value("CREATE_GAME"))
                .andExpect(jsonPath("$.entries[1].actionType").value("JOIN_GAME"));
    }
}
