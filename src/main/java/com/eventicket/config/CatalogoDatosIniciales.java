package com.eventicket.config;

import com.eventicket.domain.Categoria;
import com.eventicket.domain.Venue;
import com.eventicket.repository.CategoriaRepository;
import com.eventicket.repository.EventoRepository;
import com.eventicket.repository.VenueRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Mantiene las categorías y recintos necesarios para crear eventos.
 * Elimina las filas de los eventos de demostración que se cargaban en versiones anteriores.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CatalogoDatosIniciales implements CommandLineRunner {

    private static final List<String> TITULOS_EVENTOS_DEMO = List.of(
            "Festival Bruma",
            "Ideas que mueven",
            "Jazz bajo las estrellas",
            "Sabores de Costa Rica"
    );

    private final CategoriaRepository categoriaRepository;
    private final EventoRepository eventoRepository;
    private final VenueRepository venueRepository;
    private final TransactionTemplate transactionTemplate;

    @Override
    public void run(String... args) {
        try {
            transactionTemplate.executeWithoutResult(status -> prepararCatalogo());
        } catch (RuntimeException e) {
            log.error("No se pudo preparar el catálogo", e);
        }
    }

    private void prepararCatalogo() {
        // Los eventos creados por organizadores tienen propietario; se conservan.
        eventoRepository.deleteByOrganizadorIsNullAndTituloIn(TITULOS_EVENTOS_DEMO);

        categoria("Música");
        categoria("Conferencia");
        categoria("En vivo");
        categoria("Gastronomía");

        venue("Parque Viva", "La Guácima, Alajuela", "Alajuela");
        venue("Centro de Convenciones", "San José, Costa Rica", null);
        venue("Terraza Nómado", "Barrio Escalante, San José", "San José");
        venue("Mercado La California", "Barrio California, San José", null);
    }

    private Categoria categoria(String nombre) {
        return categoriaRepository.findByNombre(nombre).orElseGet(() -> {
            Categoria categoria = new Categoria();
            categoria.setNombre(nombre);
            return categoriaRepository.save(categoria);
        });
    }

    private Venue venue(String nombre, String direccion, String ciudad) {
        return venueRepository.findFirstByNombre(nombre).orElseGet(() -> {
            Venue venue = new Venue();
            venue.setNombre(nombre);
            venue.setDireccion(direccion);
            venue.setCiudad(ciudad);
            return venueRepository.save(venue);
        });
    }
}
