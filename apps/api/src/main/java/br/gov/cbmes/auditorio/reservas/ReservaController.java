package br.gov.cbmes.auditorio.reservas;

import br.gov.cbmes.auditorio.reservas.dto.DecisaoRequest;
import br.gov.cbmes.auditorio.reservas.dto.ReservaCreateRequest;
import br.gov.cbmes.auditorio.reservas.dto.ReservaResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import jakarta.validation.Validator;
import org.springframework.core.io.Resource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/reservas")
public class ReservaController {

    private final ReservaService reservaService;
    private final ObjectMapper objectMapper;
    private final Validator validator;

    // ✅ timezone institucional do projeto (evita divergência de data em servidor)
    private static final ZoneId ZONE_BR = ZoneId.of("America/Sao_Paulo");

    public ReservaController(ReservaService reservaService, ObjectMapper objectMapper, Validator validator) {
        this.reservaService = reservaService;
        this.objectMapper = objectMapper;
        this.validator = validator;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ReservaResponse criar(
            @RequestPart("payload") String payload,
            @RequestPart(value = "anexo", required = false) MultipartFile anexo
    ) throws Exception {

        // 1) Desserializa o JSON do payload
        ReservaCreateRequest req = objectMapper.readValue(payload, ReservaCreateRequest.class);

        // 2) Valida manualmente (porque @Valid NÃO roda em readValue)
        var violations = validator.validate(req);
        if (!violations.isEmpty()) {
            String detalhe = violations.stream()
                    .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                    .collect(Collectors.joining("; "));

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payload inválido: " + detalhe
            );
        }

        // ✅ 2.1) Regra institucional: não permitir reserva em data passada
        LocalDate hoje = LocalDate.now(ZONE_BR);

        LocalDate dataEvento = req.dataEvento();
        if (dataEvento != null && dataEvento.isBefore(hoje)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Não é possível realizar solicitação para data no passado."
            );
        }

        LocalDate dataFim = req.dataFim();
        if (dataFim != null && dataFim.isBefore(hoje)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Não é possível realizar solicitação para data no passado."
            );
        }

        // ✅ 2.2) Regra de consistência: data final não pode ser anterior à data inicial
        if (dataEvento != null && dataFim != null && dataFim.isBefore(dataEvento)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A data final não pode ser anterior à data inicial."
            );
        }

        // 3) Regra: EXTERNA exige anexo
        if (req.tipoSolicitacao() == TipoSolicitacao.EXTERNA) {
            if (anexo == null || anexo.isEmpty()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Anexo é obrigatório para solicitação EXTERNA."
                );
            }
        }

        // Repassa o anexo para o service salvar e registrar metadados
        return reservaService.criar(req, anexo);
    }

    @GetMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ReservaResponse buscar(@PathVariable Long id) {
        return reservaService.buscar(id);
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public List<ReservaResponse> listar(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String tipo,
            @RequestParam(required = false) String periodo,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate
    ) {
        if (de != null && ate != null) {
            return reservaService.listarPorIntervalo(de, ate);
        }
        return reservaService.listar();
    }

    // -----------------------------
    // ANEXO: VISUALIZAR / BAIXAR
    // -----------------------------
    @GetMapping("/{id}/anexo")
    public ResponseEntity<Resource> anexo(
            @PathVariable Long id,
            @RequestParam(name = "download", required = false, defaultValue = "0") String download
    ) {
        ReservaService.AnexoArquivo anexo = reservaService.carregarAnexo(id);

        String fileName = sanitizeFilename(anexo.fileName());
        String contentTypeRaw = (anexo.contentType() == null || anexo.contentType().isBlank())
                ? MediaType.APPLICATION_OCTET_STREAM_VALUE
                : anexo.contentType().trim();

        MediaType mediaType;
        try {
            mediaType = MediaType.parseMediaType(contentTypeRaw);
        } catch (Exception e) {
            mediaType = MediaType.APPLICATION_OCTET_STREAM;
        }

        boolean forceDownload = "1".equals(download) || "true".equalsIgnoreCase(download);

        ContentDisposition disposition = forceDownload
                ? ContentDisposition.attachment()
                .filename(fileName, StandardCharsets.UTF_8)
                .build()
                : ContentDisposition.inline()
                .filename(fileName, StandardCharsets.UTF_8)
                .build();

        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(anexo.resource());
    }

    private String sanitizeFilename(String name) {
        if (name == null || name.isBlank()) return "anexo";
        return name.replace("\"", "'").replaceAll("[\\r\\n]", "");
    }

    // -----------------------------
    // APROVAR / REPROVAR (V1) + REGRA POR PERFIL
    // -----------------------------
    @PostMapping(value = "/{id}/aprovar", produces = MediaType.APPLICATION_JSON_VALUE)
    public ReservaResponse aprovar(
            @PathVariable Long id,
            @Valid @RequestBody DecisaoRequest body,
            Authentication auth
    ) {
        return reservaService.aprovar(id, body.justificativa(), auth);
    }

    @PostMapping(value = "/{id}/reprovar", produces = MediaType.APPLICATION_JSON_VALUE)
    public ReservaResponse reprovar(
            @PathVariable Long id,
            @Valid @RequestBody DecisaoRequest body,
            Authentication auth
    ) {
        return reservaService.reprovar(id, body.justificativa(), auth);
    }
}
