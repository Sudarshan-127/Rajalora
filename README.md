# Rajalakshmi Textiles - website + admin panel

## 0. MySQL setup (once)
Install MySQL Community Server + Workbench, then in MySQL run:

    CREATE DATABASE shopdb CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
    CREATE USER 'shopuser'@'localhost' IDENTIFIED BY 'ShopDb@123';
    GRANT ALL PRIVILEGES ON shopdb.* TO 'shopuser'@'localhost';
    FLUSH PRIVILEGES;

Tables are created automatically on first run. Change 'ShopDb@123' to your own password
and use the same one in application.properties (spring.datasource.password).

## 1. Run
Needs Java 17+ and Maven.

Set your admin password (and optional AI key) first, then run:

Windows (PowerShell):
    $env:ADMIN_PASSWORD="choose-a-strong-password"
    $env:ANTHROPIC_API_KEY="sk-ant-..."      # optional, for AI auto-fill
    mvn spring-boot:run

Mac / Linux:
    export ADMIN_PASSWORD="choose-a-strong-password"
    export ANTHROPIC_API_KEY="sk-ant-..."    # optional
    mvn spring-boot:run

## 2. Open
- Website:      http://localhost:8080
- Admin login:  http://localhost:8080/login   (username: admin)

## 3. Change your WhatsApp number
Edit src/main/resources/application.properties -> shop.whatsapp
Use the country code, no + sign, e.g. 919876543210

## 4. Adding a product
Admin -> Add new product -> choose 3-4 photos -> Upload.
AI fills name, section, colour, fabric and description (if ANTHROPIC_API_KEY is set).
Check the details, add price, sizes and stock, press Save.

Photos are stored in the ./uploads folder; products are in MySQL. Back up both.

## 5. Demo products
Set shop.load-samples=true in application.properties to see sample items (needs internet for placeholder pictures).
