# IVANNA WORLD — Guía de Configuración Backend y Compilación Android

## 1. Configurar Supabase (Base de datos, Auth, RLS y Storage)
1. Crea un proyecto en Supabase.
2. Abre **SQL Editor** y ejecuta el archivo completo `supabase/schema.sql`. Esto crea las 16 tablas, políticas RLS, buckets privados (`ivanna-private-media`, `ivanna-music`) y funciones `SECURITY DEFINER` para validar acertijos y tiempo oficial en servidor.
3. En **Authentication → Providers → Email**, desactiva **Confirm email** si deseas acceso directo o mantén verificación por correo, y en **Authentication → Settings** desactiva **Allow new users to sign up** para impedir registros públicos.
4. Crea las dos cuentas privadas desde **Authentication → Users → Add user**:
   - Cuenta de **Ivanna** (rol automático `USER`).
   - Cuenta de **Isaac** (luego ejecuta en SQL Editor):
     ```sql
     UPDATE public.user_roles
     SET role = 'ADMIN'
     WHERE user_id = (SELECT id FROM auth.users WHERE email = 'CORREO_DE_ISAAC');
     ```

## 2. Configurar Credenciales en AI Studio Secrets
En el panel **Secrets** de AI Studio, agrega:
- `SUPABASE_URL`: URL de tu proyecto Supabase (ej. `https://xxxx.supabase.co`)
- `SUPABASE_ANON_KEY`: Clave `anon public` de Supabase (nunca uses `service_role` en la app móvil).

## 3. Generar APK / AAB
Desde Android Studio o línea de comandos:
- Debug APK: `./gradlew :app:assembleDebug`
- Release APK/AAB: configura el keystore de firma en el menú de exportación o `./gradlew :app:bundleRelease`.
