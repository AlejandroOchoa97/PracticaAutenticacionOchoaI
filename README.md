# PracticaAutenticacionOchoaI

Práctica Android de autenticación con Firebase mediante correo electrónico y contraseña.

## Funciones

- Registro de usuarios.
- Inicio de sesión.
- Persistencia automática de la sesión.
- Cierre de sesión.
- Validación de correo, contraseña y confirmación.
- Mensajes de progreso y error.

## Configuración de Firebase

1. Registra una app Android con el paquete `com.example.practicaautenticacionochoai`.
2. Descarga `google-services.json` y colócalo dentro de `app/`.
3. En Firebase Console habilita **Authentication > Correo electrónico/contraseña**.
4. Sincroniza y ejecuta el proyecto en Android Studio.

El plugin de Google Services se activa automáticamente cuando existe el archivo de configuración.

## Rama database

Esta rama agrega Cloud Firestore. Después de iniciar sesión permite guardar artistas en la
colección `artists` y muestra en tiempo real su nombre, descripción e imagen.

En Firebase Console crea **Firestore Database** y utiliza reglas que permitan acceso solamente
a usuarios autenticados.
