package com.universidad.productosservice.service;

import com.universidad.productosservice.domain.Producto;
import com.universidad.productosservice.repository.ProductoRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.NoSuchElementException;

// FIX Code Smell 3.1: inyeccion por constructor en lugar de @Autowired en campo
@Service
public class ProductoServiceImpl implements ProductoService {

    private final ProductoRepository productoRepository;

    public ProductoServiceImpl(ProductoRepository productoRepository) {
        this.productoRepository = productoRepository;
    }

    // FIX Code Smell 3.3: metodo principal reducido a orquestacion
    @Override
    public Producto procesarProducto(String nombre, Double precio, Integer stock,
                                     String cat, boolean activo, String proveedor) {
        validarDatos(nombre, precio, stock);
        Producto producto = new Producto();
        producto.setNombre(nombre.strip());
        producto.setStock(stock);
        aplicarPrecio(producto, precio, cat, activo);
        return productoRepository.save(producto);
    }

    // FIX Code Smell 3.3: validaciones extraidas a metodo privado (reduce CC)
    private void validarDatos(String nombre, Double precio, Integer stock) {
        // FIX Code Smell 3.2: uso de isBlank() en lugar de equals("")
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre no puede estar vacío");
        }
        if (precio == null || precio <= 0) {
            throw new IllegalArgumentException("El precio debe ser mayor a cero");
        }
        if (precio > 999999) {
            throw new IllegalArgumentException("El precio excede el máximo permitido");
        }
        if (stock == null || stock < 0) {
            throw new IllegalArgumentException("El stock no puede ser negativo");
        }
    }

    // Metodo privado para calcular precio segun categoria (reduce CC del metodo principal)
    private void aplicarPrecio(Producto producto, Double precio, String cat, boolean activo) {
        if (!activo) {
            producto.setPrecio(precio);
            return;
        }
        if (cat != null && cat.equalsIgnoreCase("premium")) {
            producto.setPrecio(precio * 0.95);
        } else if (cat != null && cat.equalsIgnoreCase("liquidacion")) {
            producto.setPrecio(precio * 0.80);
        } else {
            producto.setPrecio(precio);
        }
    }

    @Override
    public List<Producto> listar() {
        return productoRepository.findAll();
    }

    // FIX Bug Paso 2: lanza NoSuchElementException en lugar de retornar null
    @Override
    public Producto buscar(Long id) {
        return productoRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Producto no encontrado: " + id));
    }
}
