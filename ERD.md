# KodaDesk - Database Entity Relationship Diagram

```mermaid
erDiagram
    USERS {
        BIGINT Id PK
        VARCHAR Username UK
        VARCHAR EmployeeNumber UK
        VARCHAR FullName
        VARCHAR Email UK
        VARCHAR Phone
        VARCHAR PasswordHash
        BOOLEAN IsActive
        TIMESTAMPTZ CreatedAt
        TIMESTAMPTZ UpdatedAt
    }

    ROLES {
        BIGINT Id PK
        VARCHAR Code UK
        VARCHAR Name
        TEXT Description
        TIMESTAMPTZ CreatedAt
    }

    USER_ROLES {
        BIGINT UserId PK,FK
        BIGINT RoleId PK,FK
        TIMESTAMPTZ CreatedAt
    }

    SUPPORT_TEAMS {
        BIGINT Id PK
        VARCHAR Code UK
        VARCHAR Name
        TEXT Description
        BOOLEAN IsActive
        TIMESTAMPTZ CreatedAt
        TIMESTAMPTZ UpdatedAt
    }

    SUPPORT_TEAM_MEMBERS {
        BIGINT Id PK
        BIGINT SupportTeamId FK
        BIGINT UserId FK
        VARCHAR MemberRole
        BOOLEAN IsActive
        TIMESTAMPTZ JoinedAt
        TIMESTAMPTZ UpdatedAt
    }

    CATEGORIES {
        BIGINT Id PK
        BIGINT SupportTeamId FK
        VARCHAR Code UK
        VARCHAR Name
        TEXT Description
        BOOLEAN IsActive
        TIMESTAMPTZ CreatedAt
        TIMESTAMPTZ UpdatedAt
    }

    TICKETS {
        BIGINT Id PK
        VARCHAR TicketNumber UK
        BIGINT RequesterId FK
        BIGINT CategoryId FK
        BIGINT SupportTeamId FK
        BIGINT AssigneeId FK
        VARCHAR Title
        TEXT Description
        VARCHAR TicketType
        VARCHAR Priority
        VARCHAR Status
        TEXT PendingReason
        TEXT ResolutionSummary
        TEXT CancellationReason
        BIGINT Version
        TIMESTAMPTZ AssignedAt
        TIMESTAMPTZ StartedAt
        TIMESTAMPTZ ResolvedAt
        TIMESTAMPTZ ClosedAt
        TIMESTAMPTZ CancelledAt
        TIMESTAMPTZ CreatedAt
        TIMESTAMPTZ UpdatedAt
    }

    TICKET_COMMENTS {
        BIGINT Id PK
        BIGINT TicketId FK
        BIGINT AuthorId FK
        TEXT Content
        BOOLEAN IsInternal
        TIMESTAMPTZ CreatedAt
        TIMESTAMPTZ UpdatedAt
    }

    TICKET_ATTACHMENTS {
        BIGINT Id PK
        BIGINT TicketId FK
        BIGINT CommentId FK
        BIGINT UploadedBy FK
        VARCHAR OriginalFilename
        VARCHAR StoredFilename UK
        VARCHAR StoragePath
        VARCHAR ContentType
        VARCHAR FileExtension
        BIGINT FileSize
        VARCHAR Checksum
        TIMESTAMPTZ CreatedAt
    }

    TICKET_HISTORIES {
        BIGINT Id PK
        BIGINT TicketId FK
        BIGINT ActorId FK
        VARCHAR Action
        JSONB OldValues
        JSONB NewValues
        TEXT Description
        TIMESTAMPTZ CreatedAt
    }

    USERS ||--o{ USER_ROLES : has
    ROLES ||--o{ USER_ROLES : grants

    USERS ||--o{ SUPPORT_TEAM_MEMBERS : joins
    SUPPORT_TEAMS ||--o{ SUPPORT_TEAM_MEMBERS : contains

    SUPPORT_TEAMS ||--o{ CATEGORIES : handles

    USERS ||--o{ TICKETS : requests
    USERS |o--o{ TICKETS : assigned_to

    CATEGORIES ||--o{ TICKETS : classifies
    SUPPORT_TEAMS ||--o{ TICKETS : manages

    TICKETS ||--o{ TICKET_COMMENTS : contains
    USERS ||--o{ TICKET_COMMENTS : writes

    TICKETS ||--o{ TICKET_ATTACHMENTS : contains
    USERS ||--o{ TICKET_ATTACHMENTS : uploads
    TICKET_COMMENTS |o--o{ TICKET_ATTACHMENTS : contains

    TICKETS ||--o{ TICKET_HISTORIES : records
    USERS |o--o{ TICKET_HISTORIES : performs
```
