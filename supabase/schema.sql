-- ============================================================================
-- IVANNA WORLD — SUPABASE POSTGRESQL SCHEMA, RLS, STORAGE & SERVER FUNCTIONS
-- De Isaac para Ivanna
-- ============================================================================
-- Ejecutar este script completo en el SQL Editor de Supabase.
-- ============================================================================

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- 1. PROFILES
CREATE TABLE IF NOT EXISTS public.profiles (
    id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    email TEXT NOT NULL UNIQUE,
    display_name TEXT NOT NULL DEFAULT 'Ivanna',
    avatar_url TEXT,
    status TEXT NOT NULL DEFAULT 'active' CHECK (status IN ('active', 'suspended')),
    last_active_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 2. USER ROLES (Zero-trust: nunca editable desde el cliente USER)
CREATE TABLE IF NOT EXISTS public.user_roles (
    user_id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    role TEXT NOT NULL DEFAULT 'USER' CHECK (role IN ('USER', 'ADMIN')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Helper functions de seguridad en servidor
CREATE OR REPLACE FUNCTION public.is_active_user()
RETURNS BOOLEAN
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT EXISTS (
        SELECT 1 FROM public.profiles p
        WHERE p.id = auth.uid() AND p.status = 'active'
    );
$$;

CREATE OR REPLACE FUNCTION public.is_admin()
RETURNS BOOLEAN
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT EXISTS (
        SELECT 1
        FROM public.user_roles ur
        JOIN public.profiles p ON p.id = ur.user_id
        WHERE ur.user_id = auth.uid()
          AND ur.role = 'ADMIN'
          AND p.status = 'active'
    );
$$;

-- Trigger automático al crear usuario desde Supabase Auth Dashboard
CREATE OR REPLACE FUNCTION public.handle_new_user()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    INSERT INTO public.profiles (id, email, display_name)
    VALUES (
        NEW.id,
        COALESCE(NEW.email, ''),
        COALESCE(NEW.raw_user_meta_data->>'display_name', split_part(COALESCE(NEW.email, 'Ivanna'), '@', 1))
    )
    ON CONFLICT (id) DO NOTHING;

    INSERT INTO public.user_roles (user_id, role)
    VALUES (NEW.id, 'USER')
    ON CONFLICT (user_id) DO NOTHING;

    INSERT INTO public.user_preferences (user_id)
    VALUES (NEW.id)
    ON CONFLICT (user_id) DO NOTHING;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS on_auth_user_created ON auth.users;
CREATE TRIGGER on_auth_user_created
    AFTER INSERT ON auth.users
    FOR EACH ROW EXECUTE FUNCTION public.handle_new_user();

-- 3. LETTERS
CREATE TABLE IF NOT EXISTS public.letters (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    title TEXT NOT NULL,
    body TEXT NOT NULL,
    cover_image_path TEXT,
    status TEXT NOT NULL DEFAULT 'draft' CHECK (status IN ('draft', 'scheduled', 'published')),
    published_at TIMESTAMPTZ,
    author_id UUID REFERENCES auth.users(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_letters_status_pub ON public.letters(status, published_at DESC);

-- 4. LETTER FAVORITES
CREATE TABLE IF NOT EXISTS public.letter_favorites (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    letter_id UUID NOT NULL REFERENCES public.letters(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE(user_id, letter_id)
);
CREATE INDEX IF NOT EXISTS idx_letter_favorites_user ON public.letter_favorites(user_id);

-- 5. ALBUMS
CREATE TABLE IF NOT EXISTS public.albums (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    title TEXT NOT NULL,
    description TEXT NOT NULL DEFAULT '',
    category TEXT NOT NULL DEFAULT 'Momentos',
    cover_image_path TEXT,
    sort_order INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 6. MEMORIES
CREATE TABLE IF NOT EXISTS public.memories (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    album_id UUID REFERENCES public.albums(id) ON DELETE SET NULL,
    title TEXT NOT NULL,
    description TEXT NOT NULL DEFAULT '',
    image_path TEXT NOT NULL,
    memory_date DATE NOT NULL DEFAULT CURRENT_DATE,
    category TEXT NOT NULL DEFAULT 'Recuerdo',
    sort_order INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_memories_album ON public.memories(album_id, sort_order);

CREATE TABLE IF NOT EXISTS public.memory_favorites (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    memory_id UUID NOT NULL REFERENCES public.memories(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE(user_id, memory_id)
);

-- 7. FLOWERS
CREATE TABLE IF NOT EXISTS public.flowers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name TEXT NOT NULL,
    species_key TEXT NOT NULL CHECK (species_key IN (
        'loto_estelar', 'rosa_medianoche', 'orquidea_cosmica',
        'campanilla_lunar', 'flor_nebulosa', 'flor_cristal'
    )),
    meaning TEXT NOT NULL DEFAULT '',
    hidden_message TEXT NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT true,
    sort_order INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 8. DISCOVERED FLOWERS
CREATE TABLE IF NOT EXISTS public.discovered_flowers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    flower_id UUID NOT NULL REFERENCES public.flowers(id) ON DELETE CASCADE,
    discovered_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE(user_id, flower_id)
);

-- 9. SURPRISES (Protegida por RLS ADMIN + RPC SECURITY DEFINER)
CREATE TABLE IF NOT EXISTS public.surprises (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    title TEXT NOT NULL,
    description TEXT NOT NULL DEFAULT '',
    unlock_type TEXT NOT NULL CHECK (unlock_type IN ('date', 'riddle', 'hybrid')),
    unlock_at TIMESTAMPTZ,
    riddle_question TEXT,
    riddle_answer_hash TEXT,
    content_type TEXT NOT NULL DEFAULT 'text' CHECK (content_type IN ('text', 'letter', 'photo', 'gallery', 'audio')),
    content_text TEXT,
    content_media_path TEXT,
    is_active BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 10. SURPRISE ATTEMPTS
CREATE TABLE IF NOT EXISTS public.surprise_attempts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    surprise_id UUID NOT NULL REFERENCES public.surprises(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    submitted_answer TEXT NOT NULL,
    is_correct BOOLEAN NOT NULL DEFAULT false,
    attempted_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_surprise_attempts_user ON public.surprise_attempts(user_id, surprise_id);

-- 11. PLAYLISTS
CREATE TABLE IF NOT EXISTS public.playlists (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    title TEXT NOT NULL,
    description TEXT NOT NULL DEFAULT '',
    cover_image_path TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 12. TRACKS
CREATE TABLE IF NOT EXISTS public.tracks (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    playlist_id UUID REFERENCES public.playlists(id) ON DELETE SET NULL,
    title TEXT NOT NULL,
    artist TEXT NOT NULL DEFAULT 'Para Ivanna',
    audio_path TEXT,
    external_url TEXT,
    cover_image_path TEXT,
    duration_seconds INT NOT NULL DEFAULT 0,
    is_featured BOOLEAN NOT NULL DEFAULT false,
    sort_order INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 13. SPECIAL EVENTS
CREATE TABLE IF NOT EXISTS public.special_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    title TEXT NOT NULL,
    description TEXT NOT NULL DEFAULT '',
    event_date TIMESTAMPTZ NOT NULL,
    event_type TEXT NOT NULL DEFAULT 'especial',
    special_message TEXT NOT NULL DEFAULT '',
    related_surprise_id UUID REFERENCES public.surprises(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 14. USER PREFERENCES
CREATE TABLE IF NOT EXISTS public.user_preferences (
    user_id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    reduce_animations BOOLEAN NOT NULL DEFAULT false,
    auto_play_music BOOLEAN NOT NULL DEFAULT false,
    music_volume REAL NOT NULL DEFAULT 0.85,
    favorite_ambient_note TEXT NOT NULL DEFAULT '',
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 15. ACTIVITY LOGS
CREATE TABLE IF NOT EXISTS public.activity_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES auth.users(id) ON DELETE SET NULL,
    action TEXT NOT NULL,
    entity_type TEXT NOT NULL DEFAULT '',
    entity_id TEXT,
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_activity_logs_created ON public.activity_logs(created_at DESC);

-- 16. APP SETTINGS (Singleton row id = 1)
CREATE TABLE IF NOT EXISTS public.app_settings (
    id INT PRIMARY KEY DEFAULT 1 CHECK (id = 1),
    app_title TEXT NOT NULL DEFAULT 'IVANNA WORLD',
    welcome_subtitle TEXT NOT NULL DEFAULT 'DE ISAAC PARA IVANNA',
    daily_message TEXT NOT NULL DEFAULT 'Bajo este cielo azul infinito, cada estrella guarda un recuerdo nuestro.',
    theme_accent TEXT NOT NULL DEFAULT '#2563EB',
    star_intensity REAL NOT NULL DEFAULT 1.0,
    background_style TEXT NOT NULL DEFAULT 'nebula_azul',
    timezone TEXT NOT NULL DEFAULT 'America/Mexico_City',
    modules_visibility JSONB NOT NULL DEFAULT '{
        "letters": true,
        "memories": true,
        "garden": true,
        "surprises": true,
        "music": true,
        "calendar": true
    }'::jsonb,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- ============================================================================
-- ROW LEVEL SECURITY (RLS)
-- ============================================================================

ALTER TABLE public.profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.user_roles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.letters ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.letter_favorites ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.albums ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.memories ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.memory_favorites ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.flowers ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.discovered_flowers ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.surprises ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.surprise_attempts ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.playlists ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.tracks ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.special_events ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.user_preferences ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.activity_logs ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.app_settings ENABLE ROW LEVEL SECURITY;

-- Profiles
CREATE POLICY "profiles_select_self_or_admin" ON public.profiles
    FOR SELECT USING (auth.uid() = id OR public.is_admin());
CREATE POLICY "profiles_update_admin_only" ON public.profiles
    FOR UPDATE USING (public.is_admin());

-- User roles (solo lectura propia o admin; imposible auto-promoverse a ADMIN)
CREATE POLICY "roles_select_self_or_admin" ON public.user_roles
    FOR SELECT USING (auth.uid() = user_id OR public.is_admin());
CREATE POLICY "roles_admin_manage" ON public.user_roles
    FOR ALL USING (public.is_admin()) WITH CHECK (public.is_admin());

-- Letters (programadas nunca visibles antes de published_at <= now())
CREATE POLICY "letters_select_published_or_admin" ON public.letters
    FOR SELECT USING (
        public.is_admin() OR (
            public.is_active_user() AND (
                (status = 'published' AND (published_at IS NULL OR published_at <= now()))
                OR (status = 'scheduled' AND published_at IS NOT NULL AND published_at <= now())
            )
        )
    );
CREATE POLICY "letters_admin_write" ON public.letters
    FOR ALL USING (public.is_admin()) WITH CHECK (public.is_admin());

-- Letter favorites
CREATE POLICY "letter_fav_own" ON public.letter_favorites
    FOR ALL USING (auth.uid() = user_id AND public.is_active_user())
    WITH CHECK (auth.uid() = user_id AND public.is_active_user());

-- Albums & Memories
CREATE POLICY "albums_read_active" ON public.albums
    FOR SELECT USING (public.is_active_user() OR public.is_admin());
CREATE POLICY "albums_admin_write" ON public.albums
    FOR ALL USING (public.is_admin()) WITH CHECK (public.is_admin());

CREATE POLICY "memories_read_active" ON public.memories
    FOR SELECT USING (public.is_active_user() OR public.is_admin());
CREATE POLICY "memories_admin_write" ON public.memories
    FOR ALL USING (public.is_admin()) WITH CHECK (public.is_admin());

CREATE POLICY "memory_fav_own" ON public.memory_favorites
    FOR ALL USING (auth.uid() = user_id AND public.is_active_user())
    WITH CHECK (auth.uid() = user_id AND public.is_active_user());

-- Flowers & Discovered Flowers
CREATE POLICY "flowers_read_active" ON public.flowers
    FOR SELECT USING ((is_active = true AND public.is_active_user()) OR public.is_admin());
CREATE POLICY "flowers_admin_write" ON public.flowers
    FOR ALL USING (public.is_admin()) WITH CHECK (public.is_admin());

CREATE POLICY "discovered_flowers_own" ON public.discovered_flowers
    FOR ALL USING ((auth.uid() = user_id AND public.is_active_user()) OR public.is_admin())
    WITH CHECK (auth.uid() = user_id AND public.is_active_user());

-- Surprises (acceso directo SOLO ADMIN; Ivanna consulta vía RPC seguro)
CREATE POLICY "surprises_admin_only" ON public.surprises
    FOR ALL USING (public.is_admin()) WITH CHECK (public.is_admin());

CREATE POLICY "surprise_attempts_read_own_or_admin" ON public.surprise_attempts
    FOR SELECT USING (auth.uid() = user_id OR public.is_admin());

-- Playlists & Tracks
CREATE POLICY "playlists_read_active" ON public.playlists
    FOR SELECT USING (public.is_active_user() OR public.is_admin());
CREATE POLICY "playlists_admin_write" ON public.playlists
    FOR ALL USING (public.is_admin()) WITH CHECK (public.is_admin());

CREATE POLICY "tracks_read_active" ON public.tracks
    FOR SELECT USING (public.is_active_user() OR public.is_admin());
CREATE POLICY "tracks_admin_write" ON public.tracks
    FOR ALL USING (public.is_admin()) WITH CHECK (public.is_admin());

-- Special Events
CREATE POLICY "events_read_active" ON public.special_events
    FOR SELECT USING (public.is_active_user() OR public.is_admin());
CREATE POLICY "events_admin_write" ON public.special_events
    FOR ALL USING (public.is_admin()) WITH CHECK (public.is_admin());

-- User Preferences
CREATE POLICY "prefs_own" ON public.user_preferences
    FOR ALL USING (auth.uid() = user_id AND public.is_active_user())
    WITH CHECK (auth.uid() = user_id AND public.is_active_user());

-- Activity Logs
CREATE POLICY "activity_insert_active" ON public.activity_logs
    FOR INSERT WITH CHECK (auth.uid() = user_id AND public.is_active_user());
CREATE POLICY "activity_select_admin" ON public.activity_logs
    FOR SELECT USING (public.is_admin() OR auth.uid() = user_id);

-- App Settings
CREATE POLICY "settings_read_active" ON public.app_settings
    FOR SELECT USING (public.is_active_user() OR public.is_admin());
CREATE POLICY "settings_admin_write" ON public.app_settings
    FOR ALL USING (public.is_admin()) WITH CHECK (public.is_admin());

-- ============================================================================
-- SERVER-SIDE RPC FUNCTIONS (SECURITY DEFINER)
-- ============================================================================

-- A. Perfil, rol y hora oficial del servidor
CREATE OR REPLACE FUNCTION public.get_my_session_context()
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_profile public.profiles%ROWTYPE;
    v_role TEXT;
BEGIN
    IF auth.uid() IS NULL THEN
        RAISE EXCEPTION 'No authenticated session';
    END IF;

    SELECT * INTO v_profile FROM public.profiles WHERE id = auth.uid();
    SELECT role INTO v_role FROM public.user_roles WHERE user_id = auth.uid();

    UPDATE public.profiles SET last_active_at = now() WHERE id = auth.uid();

    RETURN jsonb_build_object(
        'user_id', auth.uid(),
        'email', COALESCE(v_profile.email, ''),
        'display_name', COALESCE(v_profile.display_name, 'Ivanna'),
        'status', COALESCE(v_profile.status, 'active'),
        'role', COALESCE(v_role, 'USER'),
        'server_time', now()
    );
END;
$$;

-- B. Listado seguro de sorpresas (NUNCA expone riddle_answer_hash ni contenido bloqueado)
CREATE OR REPLACE FUNCTION public.get_surprises_safe()
RETURNS TABLE (
    id UUID,
    title TEXT,
    description TEXT,
    unlock_type TEXT,
    unlock_at TIMESTAMPTZ,
    riddle_question TEXT,
    content_type TEXT,
    content_text TEXT,
    content_media_path TEXT,
    is_active BOOLEAN,
    is_unlocked BOOLEAN,
    server_time TIMESTAMPTZ,
    created_at TIMESTAMPTZ
)
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_is_admin BOOLEAN;
BEGIN
    IF NOT public.is_active_user() THEN
        RAISE EXCEPTION 'Acceso no autorizado';
    END IF;

    v_is_admin := public.is_admin();

    RETURN QUERY
    SELECT
        s.id,
        s.title,
        s.description,
        s.unlock_type,
        s.unlock_at,
        s.riddle_question,
        s.content_type,
        CASE
            WHEN v_is_admin THEN s.content_text
            WHEN s.unlock_type = 'date' AND s.unlock_at IS NOT NULL AND now() >= s.unlock_at THEN s.content_text
            WHEN s.unlock_type = 'riddle' AND EXISTS (
                SELECT 1 FROM public.surprise_attempts sa
                WHERE sa.surprise_id = s.id AND sa.user_id = auth.uid() AND sa.is_correct = true
            ) THEN s.content_text
            WHEN s.unlock_type = 'hybrid' AND s.unlock_at IS NOT NULL AND now() >= s.unlock_at AND EXISTS (
                SELECT 1 FROM public.surprise_attempts sa
                WHERE sa.surprise_id = s.id AND sa.user_id = auth.uid() AND sa.is_correct = true
            ) THEN s.content_text
            ELSE NULL
        END AS content_text,
        CASE
            WHEN v_is_admin THEN s.content_media_path
            WHEN s.unlock_type = 'date' AND s.unlock_at IS NOT NULL AND now() >= s.unlock_at THEN s.content_media_path
            WHEN s.unlock_type = 'riddle' AND EXISTS (
                SELECT 1 FROM public.surprise_attempts sa
                WHERE sa.surprise_id = s.id AND sa.user_id = auth.uid() AND sa.is_correct = true
            ) THEN s.content_media_path
            WHEN s.unlock_type = 'hybrid' AND s.unlock_at IS NOT NULL AND now() >= s.unlock_at AND EXISTS (
                SELECT 1 FROM public.surprise_attempts sa
                WHERE sa.surprise_id = s.id AND sa.user_id = auth.uid() AND sa.is_correct = true
            ) THEN s.content_media_path
            ELSE NULL
        END AS content_media_path,
        s.is_active,
        (
            CASE
                WHEN s.unlock_type = 'date' THEN (s.unlock_at IS NOT NULL AND now() >= s.unlock_at)
                WHEN s.unlock_type = 'riddle' THEN EXISTS (
                    SELECT 1 FROM public.surprise_attempts sa
                    WHERE sa.surprise_id = s.id AND sa.user_id = auth.uid() AND sa.is_correct = true
                )
                WHEN s.unlock_type = 'hybrid' THEN (
                    s.unlock_at IS NOT NULL AND now() >= s.unlock_at AND EXISTS (
                        SELECT 1 FROM public.surprise_attempts sa
                        WHERE sa.surprise_id = s.id AND sa.user_id = auth.uid() AND sa.is_correct = true
                    )
                )
                ELSE false
            END
        ) AS is_unlocked,
        now() AS server_time,
        s.created_at
    FROM public.surprises s
    WHERE (s.is_active = true OR v_is_admin)
    ORDER BY s.unlock_at ASC NULLS LAST, s.created_at DESC;
END;
$$;

-- C. Crear o actualizar sorpresa desde ADMIN hasheando la respuesta en el servidor
CREATE OR REPLACE FUNCTION public.admin_upsert_surprise(
    p_id UUID DEFAULT NULL,
    p_title TEXT DEFAULT '',
    p_description TEXT DEFAULT '',
    p_unlock_type TEXT DEFAULT 'date',
    p_unlock_at TIMESTAMPTZ DEFAULT NULL,
    p_riddle_question TEXT DEFAULT NULL,
    p_riddle_plain_answer TEXT DEFAULT NULL,
    p_content_type TEXT DEFAULT 'text',
    p_content_text TEXT DEFAULT NULL,
    p_content_media_path TEXT DEFAULT NULL,
    p_is_active BOOLEAN DEFAULT true
)
RETURNS UUID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_hash TEXT;
    v_id UUID;
BEGIN
    IF NOT public.is_admin() THEN
        RAISE EXCEPTION 'Solo el administrador puede gestionar sorpresas';
    END IF;

    IF p_riddle_plain_answer IS NOT NULL AND length(trim(p_riddle_plain_answer)) > 0 THEN
        v_hash := encode(digest(lower(trim(p_riddle_plain_answer)), 'sha256'), 'hex');
    END IF;

    IF p_id IS NULL THEN
        INSERT INTO public.surprises (
            title, description, unlock_type, unlock_at, riddle_question,
            riddle_answer_hash, content_type, content_text, content_media_path, is_active
        ) VALUES (
            p_title, p_description, p_unlock_type, p_unlock_at, p_riddle_question,
            v_hash, p_content_type, p_content_text, p_content_media_path, p_is_active
        )
        RETURNING id INTO v_id;
    ELSE
        UPDATE public.surprises
        SET title = p_title,
            description = p_description,
            unlock_type = p_unlock_type,
            unlock_at = p_unlock_at,
            riddle_question = p_riddle_question,
            riddle_answer_hash = COALESCE(v_hash, riddle_answer_hash),
            content_type = p_content_type,
            content_text = p_content_text,
            content_media_path = COALESCE(p_content_media_path, content_media_path),
            is_active = p_is_active,
            updated_at = now()
        WHERE id = p_id
        RETURNING id INTO v_id;
    END IF;

    INSERT INTO public.activity_logs (user_id, action, entity_type, entity_id)
    VALUES (auth.uid(), 'admin_upsert_surprise', 'surprise', v_id::text);

    RETURN v_id;
END;
$$;

-- D. Verificación de acertijo en servidor (sin enviar nunca la solución al teléfono)
CREATE OR REPLACE FUNCTION public.verify_surprise_riddle(
    p_surprise_id UUID,
    p_answer TEXT
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_surprise public.surprises%ROWTYPE;
    v_submitted_hash TEXT;
    v_correct BOOLEAN;
BEGIN
    IF NOT public.is_active_user() THEN
        RAISE EXCEPTION 'Acceso no autorizado';
    END IF;

    SELECT * INTO v_surprise FROM public.surprises WHERE id = p_surprise_id AND is_active = true;
    IF NOT FOUND THEN
        RETURN jsonb_build_object('unlocked', false, 'message', 'Sorpresa no disponible', 'server_time', now());
    END IF;

    IF v_surprise.unlock_type = 'hybrid' AND v_surprise.unlock_at IS NOT NULL AND now() < v_surprise.unlock_at THEN
        RETURN jsonb_build_object(
            'unlocked', false,
            'message', 'Esta cápsula aún espera su fecha cósmica de apertura.',
            'server_time', now()
        );
    END IF;

    v_submitted_hash := encode(digest(lower(trim(COALESCE(p_answer, ''))), 'sha256'), 'hex');
    v_correct := (v_surprise.riddle_answer_hash IS NOT NULL AND v_submitted_hash = v_surprise.riddle_answer_hash);

    INSERT INTO public.surprise_attempts (surprise_id, user_id, submitted_answer, is_correct)
    VALUES (p_surprise_id, auth.uid(), COALESCE(p_answer, ''), v_correct);

    IF v_correct THEN
        INSERT INTO public.activity_logs (user_id, action, entity_type, entity_id)
        VALUES (auth.uid(), 'surprise_unlocked', 'surprise', p_surprise_id::text);
        RETURN jsonb_build_object('unlocked', true, 'message', '¡Respuesta correcta! Cápsula desbloqueada.', 'server_time', now());
    ELSE
        RETURN jsonb_build_object('unlocked', false, 'message', 'Esa no es la clave estelar. Inténtalo de nuevo.', 'server_time', now());
    END IF;
END;
$$;

-- E. Estadísticas reales del Dashboard ADMIN
CREATE OR REPLACE FUNCTION public.admin_dashboard_stats()
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    IF NOT public.is_admin() THEN
        RAISE EXCEPTION 'Acceso restringido a administrador';
    END IF;

    RETURN jsonb_build_object(
        'total_letters', (SELECT count(*) FROM public.letters),
        'published_letters', (SELECT count(*) FROM public.letters WHERE status = 'published'),
        'scheduled_letters', (SELECT count(*) FROM public.letters WHERE status = 'scheduled'),
        'total_memories', (SELECT count(*) FROM public.memories),
        'total_albums', (SELECT count(*) FROM public.albums),
        'total_surprises', (SELECT count(*) FROM public.surprises),
        'unlocked_surprises', (
            SELECT count(DISTINCT s.id) FROM public.surprises s
            LEFT JOIN public.surprise_attempts sa ON sa.surprise_id = s.id AND sa.is_correct = true
            WHERE (s.unlock_type = 'date' AND s.unlock_at <= now())
               OR (s.unlock_type IN ('riddle', 'hybrid') AND sa.id IS NOT NULL AND (s.unlock_at IS NULL OR s.unlock_at <= now()))
        ),
        'active_flowers', (SELECT count(*) FROM public.flowers WHERE is_active = true),
        'total_tracks', (SELECT count(*) FROM public.tracks)
    );
END;
$$;

-- F. Gestión de usuarios ADMIN
CREATE OR REPLACE FUNCTION public.admin_list_users()
RETURNS TABLE (
    user_id UUID,
    email TEXT,
    display_name TEXT,
    role TEXT,
    status TEXT,
    last_active_at TIMESTAMPTZ
)
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    IF NOT public.is_admin() THEN
        RAISE EXCEPTION 'Acceso restringido a administrador';
    END IF;

    RETURN QUERY
    SELECT p.id, p.email, p.display_name, ur.role, p.status, p.last_active_at
    FROM public.profiles p
    JOIN public.user_roles ur ON ur.user_id = p.id
    ORDER BY p.created_at ASC;
END;
$$;

CREATE OR REPLACE FUNCTION public.admin_update_user_status(
    p_target_user_id UUID,
    p_status TEXT,
    p_revoke_sessions BOOLEAN DEFAULT false
)
RETURNS VOID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    IF NOT public.is_admin() THEN
        RAISE EXCEPTION 'Acceso restringido a administrador';
    END IF;
    IF p_status NOT IN ('active', 'suspended') THEN
        RAISE EXCEPTION 'Estado inválido';
    END IF;

    UPDATE public.profiles
    SET status = p_status, updated_at = now()
    WHERE id = p_target_user_id;

    IF p_revoke_sessions THEN
        DELETE FROM auth.refresh_tokens WHERE user_id = p_target_user_id::text;
    END IF;

    INSERT INTO public.activity_logs (user_id, action, entity_type, entity_id, metadata)
    VALUES (auth.uid(), 'admin_user_status', 'profile', p_target_user_id::text, jsonb_build_object('status', p_status, 'revoked', p_revoke_sessions));
END;
$$;

-- ============================================================================
-- STORAGE BUCKETS & POLICIES
-- ============================================================================
INSERT INTO storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
VALUES
    ('ivanna-private-media', 'ivanna-private-media', false, 15728640, ARRAY['image/webp', 'image/jpeg', 'image/png']),
    ('ivanna-music', 'ivanna-music', false, 52428800, ARRAY['audio/mpeg', 'audio/wav', 'audio/x-wav', 'audio/mp4', 'audio/m4a', 'audio/aac'])
ON CONFLICT (id) DO NOTHING;

CREATE POLICY "storage_read_active_users" ON storage.objects
    FOR SELECT USING (
        bucket_id IN ('ivanna-private-media', 'ivanna-music')
        AND (public.is_active_user() OR public.is_admin())
    );

CREATE POLICY "storage_admin_insert" ON storage.objects
    FOR INSERT WITH CHECK (
        bucket_id IN ('ivanna-private-media', 'ivanna-music')
        AND public.is_admin()
    );

CREATE POLICY "storage_admin_update" ON storage.objects
    FOR UPDATE USING (
        bucket_id IN ('ivanna-private-media', 'ivanna-music')
        AND public.is_admin()
    );

CREATE POLICY "storage_admin_delete" ON storage.objects
    FOR DELETE USING (
        bucket_id IN ('ivanna-private-media', 'ivanna-music')
        AND public.is_admin()
    );

-- ============================================================================
-- SEED INICIAL: CONFIGURACIÓN GLOBAL Y LAS 6 FLORES BIOLUMINISCENTES
-- ============================================================================
INSERT INTO public.app_settings (id) VALUES (1) ON CONFLICT (id) DO NOTHING;

INSERT INTO public.flowers (name, species_key, meaning, hidden_message, sort_order)
SELECT v.name, v.species_key, v.meaning, v.hidden_message, v.sort_order
FROM (VALUES
    ('Loto estelar', 'loto_estelar', 'Serenidad y luz eterna', 'Incluso en la noche más profunda, tu luz siempre encuentra mi órbita.', 1),
    ('Rosa de medianoche', 'rosa_medianoche', 'Amor silencioso y profundo', 'Cada pétalo guarda una palabra que aún no te he dicho en voz alta.', 2),
    ('Orquídea cósmica', 'orquidea_cosmica', 'Singularidad incomparable', 'Entre millones de galaxias, no existe nada tan especial como tú, Ivanna.', 3),
    ('Campanilla lunar', 'campanilla_lunar', 'Ternura que resuena', 'Cuando escuches el silencio de la noche, recuerda que estoy pensando en ti.', 4),
    ('Flor de nebulosa', 'flor_nebulosa', 'Sueños compartidos', 'Nuestros mejores momentos todavía están brillando delante de nosotros.', 5),
    ('Flor de cristal', 'flor_cristal', 'Pureza y verdad', 'Este universo entero existe para recordarte cuánto vales para mí.', 6)
) AS v(name, species_key, meaning, hidden_message, sort_order)
WHERE NOT EXISTS (SELECT 1 FROM public.flowers);

-- NOTA IMPORTANTE PARA ISAAC:
-- 1. Crea las cuentas de Ivanna e Isaac desde Supabase Dashboard -> Authentication -> Users (desactiva Public Signups en Authentication Settings).
-- 2. Para otorgar rol ADMIN a la cuenta de Isaac, ejecuta en SQL Editor:
--    UPDATE public.user_roles SET role = 'ADMIN' WHERE user_id = (SELECT id FROM auth.users WHERE email = 'TU_CORREO_ISAAC');
