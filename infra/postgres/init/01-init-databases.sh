#!/bin/bash
# Chạy tự động lần đầu khởi tạo volume Postgres.
# Mỗi service có database + role riêng (least privilege): role chỉ sở hữu database của mình,
# PUBLIC bị thu hồi quyền CONNECT nên service này không đọc được database của service khác.
# Mật khẩu lấy từ biến môi trường (không hardcode). Mật khẩu không được chứa dấu nháy đơn (').

create_service_db() {
    local db="$1" role="$2" password="$3"
    if [ -z "$password" ]; then
        echo "Thiếu mật khẩu cho role ${role}" >&2
        return 1
    fi
    psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname postgres <<-EOSQL
        DO \$\$
        BEGIN
            IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname = '${role}') THEN
                CREATE ROLE ${role} LOGIN PASSWORD '${password}';
            END IF;
        END
        \$\$;
        SELECT 'CREATE DATABASE ${db} OWNER ${role}'
        WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = '${db}') \gexec
        REVOKE ALL ON DATABASE ${db} FROM PUBLIC;
        GRANT CONNECT ON DATABASE ${db} TO ${role};
EOSQL
    echo "Đã tạo database ${db} (owner ${role})"
}

create_service_db user_db         user_svc         "${USER_DB_PASSWORD}"
create_service_db course_db       course_svc       "${COURSE_DB_PASSWORD}"
create_service_db enrollment_db   enrollment_svc   "${ENROLLMENT_DB_PASSWORD}"
create_service_db progress_db     progress_svc     "${PROGRESS_DB_PASSWORD}"
create_service_db assessment_db   assessment_svc   "${ASSESSMENT_DB_PASSWORD}"
create_service_db notification_db notification_svc "${NOTIFICATION_DB_PASSWORD}"
