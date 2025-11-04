package com.naevigator.server.server.ai;

import com.naevigator.server.server.ai.ClovaService;
import com.naevigator.server.server.ai.dto.CoverLetterGenerateRequest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/cover-letters")
public class CoverLetterController {

    private final ClovaService clovaService;
    public CoverLetterController(ClovaService clovaService) { this.clovaService = clovaService; }

    @GetMapping("/ping")
    public String ping() { return "ok"; }

    @PostMapping(value = "/generate", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> generate(@RequestBody CoverLetterGenerateRequest req) {
        String result = clovaService.generateCoverLetter(req);
        return ResponseEntity.ok(result);
    }


}
