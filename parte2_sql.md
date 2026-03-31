# Parte 2 - SQL (20%) - Prueba Tecnica BTG Pactual

## Consulta solicitada

Obtener los nombres de los clientes que tienen inscrito algun producto disponible solo en las sucursales que visitan.

## Interpretacion

Un cliente cumple la condicion si existe al menos un producto inscrito por ese cliente y no existe ninguna sucursal donde ese producto este disponible que el cliente no visite.

## Consulta SQL propuesta

```sql
SELECT DISTINCT c.nombre
FROM cliente c
JOIN inscripcion i
  ON i.idCliente = c.id
WHERE EXISTS (
  SELECT 1
  FROM disponibilidad d
  WHERE d.idProducto = i.idProducto
)
AND NOT EXISTS (
  SELECT 1
  FROM disponibilidad d
  WHERE d.idProducto = i.idProducto
    AND NOT EXISTS (
      SELECT 1
      FROM visitan v
      WHERE v.idCliente = c.id
        AND v.idSucursal = d.idSucursal
    )
);
```

## Explicacion breve

- `inscripcion` identifica los productos del cliente.
- `EXISTS` asegura que el producto realmente este ofrecido por al menos una sucursal.
- `NOT EXISTS` descarta cualquier producto que aparezca en una sucursal no visitada por ese cliente.
- `DISTINCT` evita repetir nombres cuando un mismo cliente cumple la regla con varios productos.

## Variante equivalente con `EXCEPT`

```sql
SELECT DISTINCT c.nombre
FROM cliente c
JOIN inscripcion i
  ON i.idCliente = c.id
WHERE EXISTS (
  SELECT 1
  FROM disponibilidad d
  WHERE d.idProducto = i.idProducto
)
AND NOT EXISTS (
  SELECT d.idSucursal
  FROM disponibilidad d
  WHERE d.idProducto = i.idProducto
  EXCEPT
  SELECT v.idSucursal
  FROM visitan v
  WHERE v.idCliente = c.id
);
```

## Observacion

Si el motor SQL no soporta `EXCEPT`, la primera consulta con `NOT EXISTS` es la opcion mas portable.
