-- =========================================================================
-- NeevPravah Credit Scoring, Underwriting, and Document Schema
-- =========================================================================

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- Documents Table
CREATE TABLE IF NOT EXISTS public.documents (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.users(id) ON DELETE CASCADE,
    document_type VARCHAR(64) NOT NULL, -- 'FD_RECEIPT', 'BANK_STATEMENT', 'AADHAAR', 'PAN', 'NOMINEE_CONSENT'
    file_name VARCHAR(255) NOT NULL,
    file_url VARCHAR(1024),
    mime_type VARCHAR(128),
    file_size BIGINT,
    verification_status VARCHAR(32) NOT NULL DEFAULT 'PENDING', -- 'PENDING', 'VERIFIED', 'REJECTED'
    rejection_reason TEXT,
    extracted_metadata JSONB,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_documents_user_id ON public.documents(user_id);
CREATE INDEX IF NOT EXISTS idx_documents_status ON public.documents(verification_status);

-- Fixed Deposits Table
CREATE TABLE IF NOT EXISTS public.fixed_deposits (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.users(id) ON DELETE CASCADE,
    bank_name VARCHAR(128) NOT NULL,
    account_number VARCHAR(64),
    fd_number VARCHAR(64) NOT NULL,
    principal_amount NUMERIC(15, 2) NOT NULL,
    interest_rate NUMERIC(5, 2),
    tenure_months INT,
    start_date DATE,
    maturity_date DATE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    is_lien_marked BOOLEAN NOT NULL DEFAULT FALSE,
    is_prematurely_closed BOOLEAN NOT NULL DEFAULT FALSE,
    verified BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_fixed_deposits_user_id ON public.fixed_deposits(user_id);

-- Bank History & Statements Table
CREATE TABLE IF NOT EXISTS public.bank_histories (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.users(id) ON DELETE CASCADE,
    bank_name VARCHAR(128) NOT NULL,
    account_number VARCHAR(64) NOT NULL,
    avg_monthly_balance NUMERIC(15, 2) NOT NULL DEFAULT 0.00,
    monthly_inflow NUMERIC(15, 2) NOT NULL DEFAULT 0.00,
    monthly_outflow NUMERIC(15, 2) NOT NULL DEFAULT 0.00,
    bounces_last_6m INT NOT NULL DEFAULT 0,
    has_salary_credits BOOLEAN NOT NULL DEFAULT FALSE,
    months_analyzed INT NOT NULL DEFAULT 6,
    verified BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_bank_histories_user_id ON public.bank_histories(user_id);

-- Nominees & Co-signers / Guardians Table
CREATE TABLE IF NOT EXISTS public.nominees (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.users(id) ON DELETE CASCADE,
    full_name VARCHAR(150) NOT NULL,
    relationship VARCHAR(64) NOT NULL, -- 'FATHER', 'MOTHER', 'LEGAL_GUARDIAN', 'SPOUSE', 'OTHER'
    phone VARCHAR(32),
    email VARCHAR(255),
    kyc_verified BOOLEAN NOT NULL DEFAULT FALSE,
    is_co_guarantor BOOLEAN NOT NULL DEFAULT FALSE,
    monthly_income NUMERIC(15, 2) DEFAULT 0.00,
    has_active_fd BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_nominees_user_id ON public.nominees(user_id);

-- Credit Assessments Table (Trust Score & Loan Limits)
CREATE TABLE IF NOT EXISTS public.credit_assessments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.users(id) ON DELETE CASCADE,
    trust_score INT NOT NULL, -- 300 to 900 (internal / bank only)
    fd_score NUMERIC(5, 2) NOT NULL, -- 0 to 100
    bank_discipline_score NUMERIC(5, 2) NOT NULL, -- 0 to 100
    nominee_score NUMERIC(5, 2) NOT NULL, -- 0 to 100
    qualitative_band VARCHAR(32) NOT NULL, -- 'EXCELLENT', 'STRONG', 'GOOD', 'NEEDS_IMPROVEMENT'
    eligible_loan_amount NUMERIC(15, 2) NOT NULL,
    collateral_fd_limit NUMERIC(15, 2) NOT NULL,
    unsecured_cashflow_limit NUMERIC(15, 2) NOT NULL,
    risk_tier VARCHAR(32) NOT NULL, -- 'LOW', 'MODERATE', 'HIGH'
    assessment_notes TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_credit_assessments_user_id ON public.credit_assessments(user_id);
