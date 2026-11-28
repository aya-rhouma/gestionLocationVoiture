package isims.gestionlocationvoiture.controller;

import isims.gestionlocationvoiture.dao.CategorieRepository;
import isims.gestionlocationvoiture.dto.response.CategorieResponse;
import isims.gestionlocationvoiture.dto.request.CategorieRequest;
import isims.gestionlocationvoiture.entities.Categorie;
import isims.gestionlocationvoiture.exception.ResourceNotFoundException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/categories")
@RequiredArgsConstructor
public class CategorieController {
    private final CategorieRepository categorieRepository;

    @GetMapping
    public List<CategorieResponse> lister() {
        return categorieRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @PostMapping @ResponseStatus(HttpStatus.CREATED) @PreAuthorize("hasRole('ADMIN')")
    public CategorieResponse creer(@Valid @RequestBody CategorieRequest request) {
        return toResponse(categorieRepository.save(apply(new Categorie(), request)));
    }

    @PutMapping("/{id}") @PreAuthorize("hasRole('ADMIN')")
    public CategorieResponse modifier(@PathVariable Long id, @Valid @RequestBody CategorieRequest request) {
        Categorie categorie = categorieRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Catégorie introuvable"));
        return toResponse(categorieRepository.save(apply(categorie, request)));
    }

    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) @PreAuthorize("hasRole('ADMIN')")
    public void supprimer(@PathVariable Long id) {
        if (!categorieRepository.existsById(id)) throw new ResourceNotFoundException("Catégorie introuvable");
        categorieRepository.deleteById(id);
    }

    private Categorie apply(Categorie categorie, CategorieRequest request) {
        categorie.setNom(request.getNom()); categorie.setTarifJournalier(request.getTarifJournalier());
        categorie.setCaution(request.getCaution()); return categorie;
    }

    private CategorieResponse toResponse(Categorie categorie) {
        return new CategorieResponse(categorie.getId(), categorie.getNom(), categorie.getTarifJournalier(), categorie.getCaution());
    }
}
