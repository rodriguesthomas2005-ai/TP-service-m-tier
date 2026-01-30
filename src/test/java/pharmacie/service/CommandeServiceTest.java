package pharmacie.service;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import pharmacie.dao.CommandeRepository;
import pharmacie.dao.LigneRepository;
import pharmacie.dao.MedicamentRepository;
import pharmacie.entity.Commande;
import pharmacie.entity.Ligne;
import pharmacie.entity.Medicament;

@SpringBootTest
@Transactional
class CommandeServiceTest {

    @Autowired
    private CommandeService service;
    @Autowired
    private MedicamentRepository medicamentRepository;
    @Autowired
    private LigneRepository ligneRepository;
    @Autowired
    private CommandeRepository commandeRepository;

    @Test
    void testAjouterLigneNouvelleLigne() {
        // utiliser la commande 99998 (non envoyée) et un médicament disponible (93)
        Ligne l = service.ajouterLigne(99998, 93, 5);
        assertNotNull(l.getId());
        Medicament m = medicamentRepository.findById(93).orElseThrow();
        assertEquals(5, m.getUnitesCommandees());
    }

    @Test
    void testAjouterLigneAjouteQuantiteSiExiste() {
        // med 98 est déjà présent dans la commande 99998 (quantite 16)
        // ajouter 4 devrait incrémenter la ligne
        Ligne l = service.ajouterLigne(99998, 98, 4);
        // retrouver la ligne
        Optional<Ligne> opt = ligneRepository.findByCommandeNumero(99998).stream().filter(li -> li.getMedicament().getReference() == 98).findFirst();
        assertTrue(opt.isPresent());
        Ligne ligne = opt.get();
        assertEquals(20, ligne.getQuantite());
        Medicament m = medicamentRepository.findById(98).orElseThrow();
        assertEquals(24, m.getUnitesCommandees()); // initial 20 + 4
    }

    @Test
    void testAjouterLigneCommandeEnvoyeeThrows() {
        assertThrows(IllegalStateException.class, () -> service.ajouterLigne(99999, 93, 1));
    }

    @Test
    void testAjouterLigneMedicamentIndisponibleThrows() {
        // medicament 97 is marked indisponible in test data
        assertThrows(IllegalStateException.class, () -> service.ajouterLigne(99998, 97, 1));
    }

    @Test
    void testSupprimerLigne() {
        // créer une ligne, puis la supprimer
        Ligne l = service.ajouterLigne(99998, 93, 3);
        int ligneId = l.getId();
        Medicament mBefore = medicamentRepository.findById(93).orElseThrow();
        int before = mBefore.getUnitesCommandees();
        service.supprimerLigne(ligneId);
        assertFalse(ligneRepository.findById(ligneId).isPresent());
        Medicament mAfter = medicamentRepository.findById(93).orElseThrow();
        assertEquals(before - 3, mAfter.getUnitesCommandees());
    }

    @Test
    void testEnregistreExpedition() {
        // expédier la commande 99998
        Commande cmd = service.enregistreExpedition(99998);
        assertNotNull(cmd.getEnvoyeele());
        Medicament m98 = medicamentRepository.findById(98).orElseThrow();
        // med98 initial unitesEnStock = 26, line quantite = 16
        assertEquals(10, m98.getUnitesEnStock());
        // initial unitesCommandees = 20 -> after -16 = 4
        assertEquals(4, m98.getUnitesCommandees());
    }
}
