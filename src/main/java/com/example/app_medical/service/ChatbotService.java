package com.example.app_medical.service;

import com.example.app_medical.dto.ChatMessageDTO;
import com.example.app_medical.dto.ChatRequestDTO;
import com.example.app_medical.dto.ChatResponseDTO;
import com.example.app_medical.entity.Patient;
import com.example.app_medical.entity.RendezVous;
import com.example.app_medical.entity.Specialite;
import com.example.app_medical.repository.PatientRepository;
import com.example.app_medical.repository.RendezVousRepository;
import com.example.app_medical.repository.SpecialiteRepository;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ChatbotService {

    private static final String URL = "https://api.groq.com/openai/v1/chat/completions";

    private final SpecialiteRepository specialiteRepo;
    private final RendezVousRepository rendezVousRepository;
    private final PatientRepository patientRepository;
    private final ObjectMapper mapper = new ObjectMapper();
    private final RestTemplate restTemplate;

    @Value("${groq.api-key}")
    private String apiKey;

    @Value("${groq.model}")
    private String model;

    public ChatbotService(SpecialiteRepository specialiteRepo,
                          RendezVousRepository rendezVousRepository,
                          PatientRepository patientRepository) {
        this.specialiteRepo = specialiteRepo;
        this.rendezVousRepository = rendezVousRepository;
        this.patientRepository = patientRepository;
        SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(5000);
        f.setReadTimeout(20000);
        this.restTemplate = new RestTemplate(f);
    }

    @Transactional
    public ChatResponseDTO repondreEtEnregistrer(ChatRequestDTO request) {
        if (request.patientId() == null) {
            throw new IllegalArgumentException("L'identifiant du patient est obligatoire.");
        }

        if (request.rendezVousId() == null) {
            throw new IllegalArgumentException("L'identifiant du rendez-vous est obligatoire.");
        }

        Patient patient = patientRepository.findById(request.patientId())
                .orElseThrow(() -> new RuntimeException("Patient introuvable avec l'id : " + request.patientId()));

        RendezVous rendezVous = rendezVousRepository.findById(request.rendezVousId())
                .orElseThrow(() -> new RuntimeException("Rendez-vous introuvable avec l'id : " + request.rendezVousId()));

        if (rendezVous.getPatient() == null || !rendezVous.getPatient().getId().equals(patient.getId())) {
            throw new IllegalArgumentException("Ce rendez-vous n'appartient pas au patient indiqué.");
        }

        ChatResponseDTO response = repondre(request.historique());

        if (response.termine() && response.resume() != null && !response.resume().isBlank()) {
            rendezVous.setResumeChatbot(response.resume());
            rendezVousRepository.save(rendezVous);
        }

        return response;
    }

    public ChatResponseDTO repondre(List<ChatMessageDTO> historique) {
        List<String> noms = specialiteRepo.findAll().stream()
                .map(Specialite::getNom)
                .toList();
        try {
            String rawJson = appelerGroq(historique, noms);
            String json = extraireJson(rawJson);
            ChatResponseDTO r = mapper.readValue(json, ChatResponseDTO.class);

            List<String> valides = (r.specialites() == null)
                    ? List.of()
                    : r.specialites().stream().filter(noms::contains).toList();

            List<String> rapides = (r.reponsesRapides() == null)
                    ? List.of()
                    : r.reponsesRapides();

            String reponseTexte = r.reponse();
            boolean estTermine = r.termine() && !valides.isEmpty();
            String resume = (r.resume() != null && !r.resume().isBlank()) ? r.resume().trim() : null;

            if (r.termine() && valides.isEmpty()) {
                estTermine = false;
                resume = null;
                reponseTexte = "Cette spécialité n'est pas disponible dans la liste proposée. Souhaitez-vous que je vous aide à choisir parmi les spécialités disponibles ?";
            }

            return new ChatResponseDTO(reponseTexte, rapides, valides, estTermine, resume);
        } catch (Exception e) {
            System.err.println("Erreur Groq : " + e.getMessage());
            return secours(historique, noms);
        }
    }

    private String extraireJson(String texte) {
        if (texte == null) {
            throw new RuntimeException("Texte vide");
        }
        int debut = texte.indexOf('{');
        int fin = texte.lastIndexOf('}');
        if (debut == -1 || fin == -1 || fin <= debut) {
            throw new RuntimeException("JSON introuvable dans : " + texte);
        }
        return texte.substring(debut, fin + 1);
    }

    private String appelerGroq(List<ChatMessageDTO> historique, List<String> noms) {
        List messages = new ArrayList();
        messages.add(Map.of("role", "system", "content", prompt(noms)));

        if (historique != null) {
            for (ChatMessageDTO m : historique) {
                String role = "user".equals(m.role()) ? "user" : "assistant";
                messages.add(Map.of("role", role, "content", m.text()));
            }
        }

        Map body = new HashMap();
        body.put("model", model);
        body.put("messages", messages);
        body.put("temperature", 0.5);
        body.put("response_format", Map.of("type", "json_object"));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(apiKey);

        HttpEntity request = new HttpEntity(body, headers);
        JsonNode res = restTemplate.postForObject(URL, request, JsonNode.class);
        if (res == null) {
            throw new RuntimeException("Réponse Groq vide");
        }

        JsonNode contentNode = res.at("/choices/0/message/content");
        if (contentNode == null || contentNode.isMissingNode() || contentNode.isNull()) {
            throw new RuntimeException("Contenu Groq vide");
        }
        return contentNode.asString();
    }

    private String prompt(List<String> noms) {
        return """
            Tu es un assistant conversationnel d'orientation médicale pour une application de rendez-vous.
            Tu discutes de façon naturelle, claire et bienveillante.
            Tu ne poses PAS de diagnostic médical certain et tu ne prescris jamais de médicament,
            mais tu réponds vraiment aux questions de l'utilisateur (par exemple si on te demande
            "ça veut dire quoi ?" ou l'explication d'un terme ou d'une spécialité).
            Réponds en français, avec des phrases fluides et variées (ne répète jamais la même phrase).
            Dis "Bonjour" UNIQUEMENT au tout premier message si l'utilisateur salue ; ne redis jamais "Bonjour" ensuite.
            Tant que tu manques d'informations ou que l'utilisateur pose une question, réponds à sa question
            puis pose UNE question courte et utile si besoin, avec "termine": false et "specialites": [].
            Quand tu as assez d'éléments pour orienter, propose une ou deux spécialités,
            uniquement parmi cette liste : %s.
            N'invente jamais une spécialité absente de cette liste.
            Si des symptômes semblent urgents ou graves (douleur à la poitrine, difficulté à respirer,
            perte de connaissance), conseille d'appeler le 190 ou de consulter en urgence.
            Réponds UNIQUEMENT avec un objet JSON valide de cette forme :
            {"reponse":"...","reponsesRapides":["..."],"specialites":["..."],"termine":false,"resume":""}
            "reponsesRapides" contient 0 à 3 réponses courtes que le patient pourrait cliquer.
            "specialites" est vide tant que tu n'orientes pas.
            "termine" vaut true seulement quand tu proposes les spécialités.
            "resume" est vide "" tant que "termine" vaut false.
            Quand "termine" vaut true :
            - ajoute dans "reponse" : Ceci n'est pas un diagnostic.
            - remplis "resume" avec un résumé court et clair des symptômes et de la spécialité conseillée.
            """.formatted(String.join(", ", noms));
    }

    private ChatResponseDTO secours(List<ChatMessageDTO> historique, List<String> noms) {
        boolean dejaParle = historique != null && historique.stream()
                .anyMatch(m -> "user".equals(m.role()));

        String texte = dejaParle
                ? "Je n'ai pas bien pu traiter ta demande à l'instant. Peux-tu reformuler ou préciser ta question ?"
                : "Bonjour ! Comment puis-je t'aider aujourd'hui ?";

        return new ChatResponseDTO(
                texte,
                List.of(),
                List.of(),
                false,
                null
        );
    }
}