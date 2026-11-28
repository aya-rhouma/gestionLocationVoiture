package isims.gestionlocationvoiture.controller;

import isims.gestionlocationvoiture.dao.OptionRepository;
import isims.gestionlocationvoiture.dto.response.OptionResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/options")
@RequiredArgsConstructor
public class OptionController {
    private final OptionRepository optionRepository;

    @GetMapping
    public List<OptionResponse> lister() {
        return optionRepository.findAll().stream()
                .map(option -> new OptionResponse(option.getId(), option.getNom(),
                        option.getPrix(), option.isTarifJournalier()))
                .toList();
    }
}
