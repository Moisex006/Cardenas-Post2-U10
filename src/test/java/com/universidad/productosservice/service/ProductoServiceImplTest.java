package com.universidad.productosservice.service;

import com.universidad.productosservice.domain.Producto;
import com.universidad.productosservice.repository.ProductoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductoServiceImplTest {

    @Mock
    private ProductoRepository productoRepository;

    @InjectMocks
    private ProductoServiceImpl productoService;

    @Captor
    private ArgumentCaptor<Producto> productoCaptor;

    // --- Paso 2: prueba del Bug corregido (buscar lanza excepcion) ---

    @Test
    void buscar_idInexistente_lanzaNoSuchElementException() {
        when(productoRepository.findById(99L)).thenReturn(Optional.empty());

        NoSuchElementException ex = assertThrows(
                NoSuchElementException.class,
                () -> productoService.buscar(99L)
        );
        assertTrue(ex.getMessage().contains("99"),
                "El mensaje debe incluir el id buscado");
    }

    @Test
    void buscar_existente_retornaProducto() {
        Producto producto = producto(1L, "Mouse", 50.0, 100);
        when(productoRepository.findById(1L)).thenReturn(Optional.of(producto));

        Producto resultado = productoService.buscar(1L);

        assertEquals("Mouse", resultado.getNombre());
        assertEquals(50.0, resultado.getPrecio());
    }

    // --- Paso 3.2: isBlank() — espacios y tabulaciones ahora lanzan excepcion ---

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "\t", "\n"})
    void procesarProducto_nombreBlanco_lanzaIllegalArgumentException(String nombre) {
        assertThrows(IllegalArgumentException.class,
                () -> productoService.procesarProducto(nombre, 100.0, 5, "general", true, "ACME"));
        verifyNoInteractions(productoRepository);
    }

    @Test
    void procesarProducto_nombreNulo_lanzaIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class,
                () -> productoService.procesarProducto(null, 100.0, 5, "general", true, "ACME"));
        verifyNoInteractions(productoRepository);
    }

    // --- Pruebas de validaciones de precio ---

    @ParameterizedTest
    @ValueSource(doubles = {0.0, -1.0, -100.0, -0.01})
    void procesarProducto_precioInvalido_lanzaIllegalArgumentException(double precio) {
        assertThrows(IllegalArgumentException.class,
                () -> productoService.procesarProducto("Producto", precio, 5, "general", true, "ACME"));
        verifyNoInteractions(productoRepository);
    }

    @Test
    void procesarProducto_precioExcesivoMayorA999999_lanzaIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class,
                () -> productoService.procesarProducto("Laptop", 1_000_000.0, 5, "general", true, "ACME"));
        verifyNoInteractions(productoRepository);
    }

    // --- Pruebas de stock ---

    @Test
    void procesarProducto_stockNegativo_lanzaIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class,
                () -> productoService.procesarProducto("Producto", 100.0, -1, "general", true, "ACME"));
        verifyNoInteractions(productoRepository);
    }

    // --- Pruebas de logica de negocio ---

    @Test
    void procesarProducto_datosValidos_retornaProductoGuardado() {
        Producto guardado = producto(1L, "Laptop", 1500.0, 10);
        when(productoRepository.save(any(Producto.class))).thenReturn(guardado);

        Producto resultado = productoService.procesarProducto("Laptop", 1500.0, 10, "general", true, "ACME");

        assertNotNull(resultado.getId());
        assertEquals("Laptop", resultado.getNombre());
        verify(productoRepository, times(1)).save(any(Producto.class));
    }

    @Test
    void procesarProducto_categoriaPremium_aplicaDescuento5Porciento() {
        when(productoRepository.save(any())).thenAnswer(inv -> {
            Producto p = inv.getArgument(0);
            p.setId(1L);
            return p;
        });

        productoService.procesarProducto("Laptop Pro", 1000.0, 5, "premium", true, "ACME");

        verify(productoRepository).save(productoCaptor.capture());
        assertEquals(950.0, productoCaptor.getValue().getPrecio());
    }

    @Test
    void procesarProducto_categoriaLiquidacion_aplicaDescuento20Porciento() {
        when(productoRepository.save(any())).thenAnswer(inv -> {
            Producto p = inv.getArgument(0);
            p.setId(2L);
            return p;
        });

        productoService.procesarProducto("Tablet", 200.0, 3, "liquidacion", true, "ACME");

        verify(productoRepository).save(productoCaptor.capture());
        assertEquals(160.0, productoCaptor.getValue().getPrecio());
    }

    @Test
    void procesarProducto_activoFalse_usaPrecioOriginal() {
        when(productoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        productoService.procesarProducto("Monitor", 500.0, 8, "premium", false, "ACME");

        verify(productoRepository).save(productoCaptor.capture());
        assertEquals(500.0, productoCaptor.getValue().getPrecio());
    }

    @Test
    void listar_productosExistentes_retornaListaCompleta() {
        List<Producto> productos = List.of(
                producto(1L, "Laptop", 1500.0, 10),
                producto(2L, "Mouse", 50.0, 100));
        when(productoRepository.findAll()).thenReturn(productos);

        List<Producto> resultado = productoService.listar();

        assertEquals(2, resultado.size());
        verify(productoRepository).findAll();
    }

    @Test
    void getEstado_stockBajo_retornaBajo() {
        Producto p = producto(1L, "Teclado", 80.0, 3);
        assertEquals("BAJO", p.getEstado());
    }

    @Test
    void getEstado_stockCero_retornaAgotado() {
        Producto p = producto(1L, "Teclado", 80.0, 0);
        assertEquals("AGOTADO", p.getEstado());
    }

    @Test
    void getEstado_stockNulo_retornaDesconocido() {
        Producto p = new Producto();
        p.setStock(null);
        assertEquals("DESCONOCIDO", p.getEstado());
    }

    private Producto producto(Long id, String nombre, Double precio, Integer stock) {
        Producto p = new Producto();
        p.setId(id);
        p.setNombre(nombre);
        p.setPrecio(precio);
        p.setStock(stock);
        return p;
    }
}
