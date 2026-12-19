-- Categories are real reference data (needed in production too), so they live in a migration.
INSERT INTO categories (name, slug, icon, description, created_at, updated_at) VALUES
('Electronics',      'electronics',      'Cpu',        'Cameras, audio, TVs and more',          CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6)),
('Mobiles',          'mobiles',          'Smartphone', 'Smartphones and tablets',               CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6)),
('Laptops',          'laptops',          'Laptop',     'Laptops, MacBooks and accessories',     CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6)),
('Fashion',          'fashion',          'Shirt',      'Clothing, shoes and bags',              CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6)),
('Furniture',        'furniture',        'Armchair',   'Sofas, tables, beds and storage',       CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6)),
('Books',            'books',            'BookOpen',   'Textbooks, novels and collections',     CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6)),
('Sports',           'sports',           'Dumbbell',   'Cycles, fitness and sports gear',       CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6)),
('Home Appliances',  'home-appliances',  'Microwave',  'Kitchen and home appliances',           CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6)),
('Gaming',           'gaming',           'Gamepad2',   'Consoles, games and controllers',       CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6)),
('Accessories',      'accessories',      'Watch',      'Watches, headphones and more',          CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6));
