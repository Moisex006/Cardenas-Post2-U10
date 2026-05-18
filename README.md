# Cardenas Post2 U10 — Métricas de Calidad y SonarQube

[![CI con SonarQube](https://github.com/Moisex006/Cardenas-Post2-U10/actions/workflows/ci.yml/badge.svg)](https://github.com/TU_USUARIO/cardenas-post2-u10/actions/workflows/ci.yml)

Laboratorio Post-Contenido 2 — Unidad 10: Quality Gate personalizado, corrección de hallazgos SonarQube e integración con GitHub Actions.

## Prerrequisitos

| Herramienta     | Versión/uso                                    |
|-----------------|------------------------------------------------|
| Java            | JDK 21 o superior                              |
| Maven           | Maven Wrapper incluido: `.\mvnw.cmd`           |
| Docker Desktop  | Requerido para SonarQube local                 |
| IntelliJ IDEA   | Importar como proyecto Maven                   |

---

## Paso 1 — Quality Gate "Estándar Universidad"

Desde `http://localhost:9000` → **Quality Gates → Create**:

| Condición                        | Operador          | Umbral |
|----------------------------------|-------------------|--------|
| Bugs                             | is greater than   | 0      |
| Coverage                         | is less than      | 60%    |
| Code Smells                      | is greater than   | 5      |
| Duplicated Lines (%)             | is greater than   | 5%     |

Luego: **Project Settings → Quality Gate → Estándar Universidad**.

![quality-gate.png](capture/quality-gate.png)

---

## Paso 2 — Bug corregido: orElse(null) → orElseThrow()

**Antes (Bug):**
```java
public Producto buscar(Long id) {
    return repo.findById(id).orElse(null);
}
```

**Después (corregido en `ProductoServiceImpl.java`):**
```java
public Producto buscar(Long id) {
    return productoRepository.findById(id)
        .orElseThrow(() -> new NoSuchElementException("Producto no encontrado: " + id));
}
```

---

## Paso 3 — Code Smells corregidos

### 3.1 Inyección por constructor (reemplaza @Autowired en campo)
```java
// ANTES
@Autowired
private ProductoRepository repo;

// DESPUÉS
private final ProductoRepository productoRepository;
public ProductoServiceImpl(ProductoRepository productoRepository) {
    this.productoRepository = productoRepository;
}
```

### 3.2 isBlank() reemplaza equals("")
```java
// ANTES
if (n == null || n.equals("")) { ... }

// DESPUÉS
if (nombre == null || nombre.isBlank()) { ... }
```

### 3.3 Extracción de método para reducir Complejidad Ciclomática
El método `procesarProducto()` fue refactorizado extrayendo `validarDatos()` y `aplicarPrecio()` como métodos privados, reduciendo la CC del método principal.

---

## Ejecutar localmente

```powershell
# 1. Levantar SonarQube
docker run -d --name sonarqube -p 9000:9000 -e SONAR_ES_BOOTSTRAP_CHECKS_DISABLE=true sonarqube:community

# 2. Build + pruebas + JaCoCo + análisis
.\mvnw.cmd clean verify sonar:sonar `
  '-Dsonar.host.url=http://localhost:9000' `
  '-Dsonar.projectKey=Cardenas_Post1_U10-master' `
  '-Dsonar.projectName=Cardenas_Post1_U10-master' `
  '-Dsonar.token=sqp_d8f6339b3bad96bdddb424d5526a0f7f5cd01ea8'
```

---

## Comparativa antes / después

| Métrica         | Análisis 1 (Post-1) | Análisis 2 (Post-2) | Cambio |
|-----------------|--------------------:|--------------------:|--------|
| Bugs            | 1                   | 0                   | -1     |
| Vulnerabilidades| 1                   | 1                   |        |
| Code Smells     | 3                   | 0                   | -3     |
| Cobertura       | 69.4%               | ~85%                | +      |
| Quality Gate    | —                   | Passed / Failed*    |        |

> *La cobertura puede no alcanzar 60% en el primer análisis Post-2 hasta agregar más pruebas de integración.

---

## Capturas de evidencia

### Dashboard — Análisis (Post-Contenido 2)

![sonar-dashboard-post2.png](capture/sonar-dashboard-post2.png)

### Quality Gate "Estándar Universidad"

![quality-gate.png](capture/quality-gate.png)

---

## Historial de commits

| # | Descripción                                                      |
|---|------------------------------------------------------------------|
| 1 | `docs: análisis inicial Post-Contenido 1 documentado`            |
| 2 | `fix: bug orElse(null), code smells constructor/isBlank/CC`      |
| 3 | `ci: integración GitHub Actions con SonarQube Cloud`             |