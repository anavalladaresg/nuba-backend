create table app_users (
    id uuid primary key,
    clerk_user_id varchar(255) not null unique,
    email varchar(255) not null,
    display_name varchar(255),
    timezone varchar(100) not null default 'Europe/Madrid',
    created_at timestamp with time zone not null,
    updated_at timestamp with time zone not null
);

create table user_work_settings (
    id uuid primary key,
    user_id uuid not null unique,
    same_hours_every_day boolean not null,
    default_daily_minutes integer,
    lunch_counts_as_work_time boolean not null,
    dark_mode_enabled boolean not null,
    created_at timestamp with time zone not null,
    updated_at timestamp with time zone not null,
    constraint fk_user_work_settings_user
        foreign key (user_id) references app_users (id),
    constraint chk_default_daily_minutes_non_negative
        check (default_daily_minutes is null or default_daily_minutes >= 0)
);

create table user_daily_goals (
    id uuid primary key,
    user_id uuid not null,
    day_of_week smallint not null,
    target_minutes integer not null,
    created_at timestamp with time zone not null,
    updated_at timestamp with time zone not null,
    constraint fk_user_daily_goals_user
        foreign key (user_id) references app_users (id),
    constraint uq_user_daily_goal_unique
        unique (user_id, day_of_week),
    constraint chk_day_of_week_valid
        check (day_of_week between 1 and 7),
    constraint chk_target_minutes_non_negative
        check (target_minutes >= 0)
);

create table calendar_special_days (
    id uuid primary key,
    special_date date not null unique,
    special_type varchar(50) not null,
    name varchar(255) not null,
    region_code varchar(20),
    created_at timestamp with time zone not null,
    constraint chk_special_type_valid
        check (special_type = 'HOLIDAY')
);

create table work_sessions (
    id uuid primary key,
    user_id uuid not null,
    work_date date not null,
    start_time timestamp with time zone not null,
    end_time timestamp with time zone,
    status varchar(20) not null,
    goal_minutes integer not null,
    worked_minutes integer not null,
    break_minutes integer not null,
    extra_minutes integer not null,
    notes text,
    created_at timestamp with time zone not null,
    updated_at timestamp with time zone not null,
    constraint fk_work_sessions_user
        foreign key (user_id) references app_users (id),
    constraint chk_goal_minutes_non_negative
        check (goal_minutes >= 0),
    constraint chk_worked_minutes_non_negative
        check (worked_minutes >= 0),
    constraint chk_break_minutes_non_negative
        check (break_minutes >= 0),
    constraint chk_work_session_status_valid
        check (status in ('ACTIVE', 'PAUSED', 'COMPLETED', 'EDITED'))
);

create table break_sessions (
    id uuid primary key,
    work_session_id uuid not null,
    break_type varchar(20) not null default 'LUNCH',
    start_time timestamp with time zone not null,
    end_time timestamp with time zone,
    duration_minutes integer not null default 0,
    created_at timestamp with time zone not null,
    updated_at timestamp with time zone not null,
    constraint fk_break_sessions_work_session
        foreign key (work_session_id) references work_sessions (id),
    constraint chk_break_duration_non_negative
        check (duration_minutes >= 0),
    constraint chk_break_type_valid
        check (break_type in ('LUNCH', 'OTHER'))
);

create table manual_edit_logs (
    id uuid primary key,
    work_session_id uuid not null,
    user_id uuid not null,
    field_changed varchar(100) not null,
    old_value text,
    new_value text,
    reason text,
    edited_at timestamp with time zone not null,
    constraint fk_manual_edit_logs_user
        foreign key (user_id) references app_users (id),
    constraint fk_manual_edit_logs_work_session
        foreign key (work_session_id) references work_sessions (id)
);

create table notification_settings (
    id uuid primary key,
    user_id uuid not null unique,
    smart_reminders_enabled boolean not null,
    remind_start boolean not null,
    remind_pause boolean not null,
    remind_stop boolean not null,
    created_at timestamp with time zone not null,
    updated_at timestamp with time zone not null,
    constraint fk_notification_settings_user
        foreign key (user_id) references app_users (id)
);
