-- GarageFlow schema, version 1. Money is stored as whole cents (INTEGER), dates as ISO-8601 text.
CREATE TABLE IF NOT EXISTS app_meta (
    meta_key TEXT PRIMARY KEY,
    meta_value TEXT NOT NULL
);
CREATE TABLE IF NOT EXISTS customers (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    full_name TEXT NOT NULL CHECK (length(trim(full_name)) > 0),
    phone TEXT NOT NULL,
    email TEXT,
    address TEXT,
    created_date TEXT NOT NULL
);
CREATE TABLE IF NOT EXISTS vehicles (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    customer_id INTEGER NOT NULL REFERENCES customers(id) ON DELETE RESTRICT,
    make TEXT NOT NULL,
    model TEXT NOT NULL,
    model_year INTEGER NOT NULL CHECK (model_year >= 1900),
    license_plate TEXT NOT NULL UNIQUE,
    vin TEXT NOT NULL UNIQUE CHECK (length(vin) = 17),
    mileage INTEGER NOT NULL CHECK (mileage >= 0),
    vehicle_type TEXT NOT NULL,
    notes TEXT
);
CREATE TABLE IF NOT EXISTS employees (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    full_name TEXT NOT NULL,
    phone TEXT NOT NULL,
    email TEXT,
    role TEXT NOT NULL CHECK (role IN ('MECHANIC','MANAGER')),
    position TEXT NOT NULL,
    salary_cents INTEGER CHECK (salary_cents IS NULL OR salary_cents >= 0),
    hire_date TEXT NOT NULL,
    active INTEGER NOT NULL DEFAULT 1,
    specialty TEXT
);
CREATE TABLE IF NOT EXISTS service_items (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL UNIQUE COLLATE NOCASE,
    description TEXT,
    price_cents INTEGER NOT NULL CHECK (price_cents >= 0),
    duration_minutes INTEGER NOT NULL CHECK (duration_minutes > 0),
    active INTEGER NOT NULL DEFAULT 1
);
CREATE TABLE IF NOT EXISTS repair_orders (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    order_number TEXT NOT NULL UNIQUE,
    customer_id INTEGER NOT NULL REFERENCES customers(id) ON DELETE RESTRICT,
    vehicle_id INTEGER NOT NULL REFERENCES vehicles(id) ON DELETE RESTRICT,
    mechanic_id INTEGER REFERENCES employees(id) ON DELETE RESTRICT,
    created_at TEXT NOT NULL,
    planned_date TEXT,
    completed_at TEXT,
    problem TEXT NOT NULL,
    diagnosis TEXT,
    status TEXT NOT NULL,
    labor_cents INTEGER NOT NULL DEFAULT 0 CHECK (labor_cents >= 0),
    parts_cents INTEGER NOT NULL DEFAULT 0 CHECK (parts_cents >= 0),
    total_cents INTEGER NOT NULL DEFAULT 0 CHECK (total_cents >= 0),
    notes TEXT
);
CREATE TABLE IF NOT EXISTS parts (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL,
    sku TEXT NOT NULL UNIQUE COLLATE NOCASE,
    description TEXT,
    category TEXT NOT NULL,
    supplier TEXT,
    purchase_cents INTEGER NOT NULL CHECK (purchase_cents >= 0),
    selling_cents INTEGER NOT NULL CHECK (selling_cents >= 0),
    quantity INTEGER NOT NULL CHECK (quantity >= 0),
    min_stock INTEGER NOT NULL CHECK (min_stock >= 0)
);
CREATE TABLE IF NOT EXISTS repair_tasks (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    repair_order_id INTEGER NOT NULL REFERENCES repair_orders(id) ON DELETE CASCADE,
    task_type TEXT NOT NULL CHECK (task_type IN ('SERVICE','LABOR','PART')),
    service_item_id INTEGER REFERENCES service_items(id) ON DELETE RESTRICT,
    part_id INTEGER REFERENCES parts(id) ON DELETE RESTRICT,
    description TEXT NOT NULL,
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    unit_price_cents INTEGER NOT NULL CHECK (unit_price_cents >= 0)
);
CREATE TABLE IF NOT EXISTS order_status_history (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    repair_order_id INTEGER NOT NULL REFERENCES repair_orders(id) ON DELETE CASCADE,
    status TEXT NOT NULL,
    changed_at TEXT NOT NULL
);
CREATE TABLE IF NOT EXISTS appointments (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    customer_id INTEGER NOT NULL REFERENCES customers(id) ON DELETE RESTRICT,
    vehicle_id INTEGER NOT NULL REFERENCES vehicles(id) ON DELETE RESTRICT,
    mechanic_id INTEGER REFERENCES employees(id) ON DELETE RESTRICT,
    start_at TEXT NOT NULL,
    duration_minutes INTEGER NOT NULL CHECK (duration_minutes > 0),
    reason TEXT NOT NULL,
    status TEXT NOT NULL
);
CREATE TABLE IF NOT EXISTS inventory_transactions (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    part_id INTEGER NOT NULL REFERENCES parts(id) ON DELETE RESTRICT,
    repair_order_id INTEGER REFERENCES repair_orders(id) ON DELETE RESTRICT,
    movement_type TEXT NOT NULL,
    quantity_change INTEGER NOT NULL CHECK (quantity_change <> 0),
    quantity_after INTEGER NOT NULL CHECK (quantity_after >= 0),
    occurred_at TEXT NOT NULL,
    note TEXT
);
CREATE TABLE IF NOT EXISTS payments (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    repair_order_id INTEGER NOT NULL REFERENCES repair_orders(id) ON DELETE RESTRICT,
    amount_cents INTEGER NOT NULL CHECK (amount_cents > 0),
    paid_at TEXT NOT NULL,
    method TEXT NOT NULL,
    reference TEXT
);
CREATE INDEX IF NOT EXISTS idx_vehicles_customer ON vehicles(customer_id);
CREATE INDEX IF NOT EXISTS idx_orders_customer ON repair_orders(customer_id);
CREATE INDEX IF NOT EXISTS idx_orders_vehicle ON repair_orders(vehicle_id);
CREATE INDEX IF NOT EXISTS idx_orders_status ON repair_orders(status);
CREATE INDEX IF NOT EXISTS idx_orders_created ON repair_orders(created_at);
CREATE INDEX IF NOT EXISTS idx_tasks_order ON repair_tasks(repair_order_id);
CREATE INDEX IF NOT EXISTS idx_history_order ON order_status_history(repair_order_id);
CREATE INDEX IF NOT EXISTS idx_appointments_start ON appointments(start_at);
CREATE INDEX IF NOT EXISTS idx_appointments_mechanic ON appointments(mechanic_id, start_at);
CREATE INDEX IF NOT EXISTS idx_inventory_part ON inventory_transactions(part_id);
CREATE INDEX IF NOT EXISTS idx_payments_order ON payments(repair_order_id);
CREATE INDEX IF NOT EXISTS idx_payments_date ON payments(paid_at);
