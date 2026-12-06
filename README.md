# HASSMARKT Terminal-Based E-Commerce Application 

*Course:* CMPE 343 Fall 2026-2027 (First Project)   

*Group Number:* Group 10 

## Group Members 

- *Berkay Kutlu* (20231701040): Project setup, database integration, user authentication, user role hierarchy, account settings, UI animations, product catalog management, admin module features. 

- *Efe Deniz Işıkören* (20241701066): Managing Console UI and ANSI animations, InputHelper and EndOfInputException utilities and AdminService which allows undo and admin oversight. 

- *Emir Buğra Gündoğdu* (20241701041):  Main menu operations, product details such as name, price, category and stock, product catalog and seller tools and the sample product data. 

- *İsmet Hancıoğlu* (20231701013): Coupon system, Cart and order system, shopping cart, Cash on delivery checkout, Wheel of Fortune, ratings and purchase history, form cancellation and validation enhancements. 

 

--- 

 

## Project Description 

Our CMPE343 project is a java and MySQL terminal-based e-commerce developed application called HASSMARKT. As default, there are three user roles: customer, seller and admin. Our project focuses on object-oriented programming concepts which we have learned in class and with relational database integration. In addition, UTF-8 Turkish character support, terminal ASCII animations and colorful ANSI console formatting are part of the main project.  

--- 
## About the Application 

### 1. User Roles and Operations 

- Authentication & Accounts: Users can register as a customer or apply to become seller during registration, users can log in and log out, and they can try again if their username or password is wrong. Passwords are hidden while users typing their password and stored as salted PBKDF2-HMAC-SHA256 hashes. 

- Customer Operations: 

  - Customers can browse all active products, filter products by category (as Home and Furniture, Stationery and Office, Electronics), search products by name, and sorts them by price, rating, or name (ascending/descending). 

  - Customers can manage an in-memory shopping cart (adding or removing items which they can check the stock live, clear cart, and view VAT-inclusive totals with a free-shipping progress bar). 

 Orders are simulated with Cash on Delivery. VAT rates for Home and Furniture 10%, Stationery and Office 20%, Electronics 20%. Shipping is calculated by %10 of total value or free for $1000 or more. Coupons can be used optionally. Stock is updated in database transaction and delivery receipt is printed on the screen. 

  - Earn 1 Wheel of Fortune spin per completed order and win either a percentage coupon (5%, 10%, 15%, 20% off) or a fixed-amount coupon ($25, $50, $75, $100 off) based on the user's luck. 

  - Rate previously purchased products (1–5 stars), automatically updating the product's average rating. 

  - View itemized purchase history and summary statistics. 

  - Update personal account settings (first name, surname, email, password with current-password verification) and undo the last personal change with confirmation. 

  - Apply to become a Seller (PENDING status until reviewed by an Admin). 

- Seller Operations: Seller can utilize all the customer operations plus adding new products, updating, archiving and restoring their own products, viewing their sales history and viewing the seller activity statistics. 

- Admin Operations: Admin has the customer features, plus checking seller applications waiting for approval (whether approved or rejected), undoing the last admin action with confirmation, viewing all users and all products without exposing password hashes, and viewing overall system statistics and leaderboards. 

### 2. Object-Oriented Architecture (18 Classes) 

Models and Inheritance: User => Customer => Seller/Admin, Product. 

Polymorphic Coupons: Coupon => FixedAmountCoupon and PercentageCoupon 

Services: SellerService, AdminService, CartAndOrderService and AuthService. 

Controller and Utilities: Main, ConsoleUI, InputHelper, Database, CenteredOutputStream and EndOfInputException. 

### 3. Database and Security 

Database includes 7 tables which are users, products, coupons, orders, order_items, ratings, undo_logs. It supports Turkish characters. For example, Göktuğ Ateş. 

Dataset has at least 45 products and 15 products per category. 

Security and Reliability:  Database queries use PreparedStatement to prevent SQL injection. In addition, console inputs  are validated so invalid parameters or wrong inputs cannot crash the program. 


### 4. Additional Features 

- Animated ASCII startup and shutdown screens, order celebration, Wheel of Fortune spin animation, coupon price-drop animation, free-shipping progress bar, star rating with score-based facial reactions, admin approval/rejection animation, animated horizontal bar charts for Seller and Admin statistics, loyalty XP/rank progression, and a hidden team credits screen can access by entering 343 in the Main Menu. 

--- 

## Required Setup 

Java JDK: JDK 17 or new versions. 

MySQL Server: MySQL 8.0+ running on localhost: 3306. 

JDBC Driver: lib/mysql-connector-j-26.10.0.jar 

Database Name: ecommerce_db 

Username: myuser 

Password: 1234 

--- 

## Step-by-Step Instructions to Run 

### Step 1: Set Up the MySQL User and Database 

1. Make sure your MySQL Server is running on localhost:3306. 

2. Open the MySQL console and run the commands below. They create the `myuser` account if it doesn’t already exist and give it access to the project database. 

```sql 

   CREATE USER IF NOT EXISTS 'myuser'@'localhost' IDENTIFIED BY '1234'; 

   GRANT ALL PRIVILEGES ON ecommerce_db.* TO 'myuser'@'localhost'; 

   FLUSH PRIVILEGES; 
```
    

 3. Import the exported database file Dump20261206.sql into MySQL: 

Use MySQL Workbench: Go to Server -> Data Import, choose Import from Self-Contained File, select Dump20261206.sql and then click Start Import. 

Use Command Line: 

  mysql -u root -p < Dump20261206.sql 

 
### Step 2: Compile and Run the Application 

  Windows Batch Script: 

Double click on run.bat file or run it from Windows Terminal inside the project folder with following command: 

.\run.bat 

Manual Compilation and Execution: 

For Windows: 

chcp 65001  

 javac -encoding UTF-8 -cp "lib/*" -d out src\*.java  

 java -Dui.animations=true -cp "out;lib/*" Main  

For macOS and Linux: 

javac -encoding UTF-8 -cp "lib/*" -d out src/*.java  

java -Dui.animations=true -cp "out:lib/*" Main 

### Step 3: Default Test Accounts 

Role: Customer -> username: cust password: cust 

Role: Seller -> username: sell password: sell 

Role: Admin -> username: admin password: admin 


### Step 4: View Javadoc Documentation 

Open the javadoc/index.html file in any web browser to view the HTML documentation which was generated for the methods, constructors and classes. 