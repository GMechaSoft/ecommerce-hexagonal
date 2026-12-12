# Frontend

Cliente Angular del e-commerce. Generado con [Angular CLI](https://github.com/angular/angular-cli)
22.3.1.

## Servidor de desarrollo

```bash
npm start
```

Abre `http://localhost:4200/`. La aplicación se recarga sola al modificar cualquier archivo
fuente.

## Generar código

Para crear un componente nuevo:

```bash
npx ng generate component nombre-del-componente
```

Para ver todos los esquemas disponibles (`component`, `directive`, `pipe`, …):

```bash
npx ng generate --help
```

## Compilación

```bash
npm run build
```

Compila el proyecto y deja los artefactos en `dist/`. Por defecto, la compilación de producción
optimiza la aplicación para rendimiento y velocidad.

Para recompilar automáticamente en modo desarrollo: `npm run watch`.

## Pruebas unitarias

Las pruebas usan [Vitest](https://vitest.dev/):

```bash
npm test
```

Para ejecutar un solo archivo de pruebas:

```bash
npx ng test --include src/app/app.spec.ts
```

## Formato

```bash
npx prettier --check src
```

## Pruebas de extremo a extremo

No hay ningún framework e2e configurado; Angular CLI no incluye uno por defecto.

## Más información

[Referencia de comandos de Angular CLI](https://angular.dev/tools/cli).
