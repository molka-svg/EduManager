package edumanager.backend.controller;

import java.time.LocalDate;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

/** Réponses HTTP de fichiers à télécharger (CSV, PDF). */
final class Telechargement {

    private static final MediaType CSV = new MediaType("text", "csv", java.nio.charset.StandardCharsets.UTF_8);

    private Telechargement() {
    }

    /** "etudiants" -> fichier "etudiants-2026-12-18.csv" */
    static ResponseEntity<byte[]> csv(String nom, byte[] contenu) {
        return fichier(nom + "-" + LocalDate.now() + ".csv", CSV, contenu);
    }

    static ResponseEntity<byte[]> pdf(String nomFichier, byte[] contenu) {
        return fichier(nomFichier, MediaType.APPLICATION_PDF, contenu);
    }

    private static ResponseEntity<byte[]> fichier(String nomFichier, MediaType type, byte[] contenu) {
        return ResponseEntity.ok()
                .contentType(type)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(nomFichier).build().toString())
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(contenu);
    }
}
