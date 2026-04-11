# Canteen Management System

Sai Vishnu M - 251090700133

## 1. Create Database

```sql
CREATE DATABASE canteen_db;
USE canteen_db;

CREATE TABLE users (
  id INT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(50) NOT NULL,
  password VARCHAR(50) NOT NULL
);

CREATE TABLE food_items (
  id INT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(100) NOT NULL,
  price DECIMAL(10,2) NOT NULL
);

CREATE TABLE inventory (
  id INT AUTO_INCREMENT PRIMARY KEY,
  food_item_id INT NOT NULL,
  stock INT NOT NULL,
  FOREIGN KEY (food_item_id) REFERENCES food_items(id)
);

CREATE TABLE transactions (
  id INT AUTO_INCREMENT PRIMARY KEY,
  student_id VARCHAR(50) NOT NULL,
  total_amount DECIMAL(10,2) NOT NULL,
  order_date DATETIME DEFAULT NOW()
);
```

## 2. Insert Sample Data

```sql
INSERT INTO users (username, password) VALUES
  ('staff01', '1234'),
  ('staff02', 'pass');

INSERT INTO food_items (name, price) VALUES
  ('Idli (2 pcs)', 20.00),
  ('Coffee', 15.00),
  ('Sandwich', 40.00),
  ('Samosa', 10.00),
  ('Veg Pulao', 55.00),
  ('Lemon Juice', 18.00);

INSERT INTO inventory (food_item_id, stock) VALUES
  (1, 50), (2, 80), (3, 30),
  (4, 60), (5, 25), (6, 40);
```

## 3. Run the Application

### Step 1: Compile (find your jar name first with: ls lib/)
```javac -cp "lib/mariadb-java-client.jar" -d out src/canteen/*.java```

### Step 2: Run
```java -cp "out:lib/mariadb-java-client.jar" canteen.Main```

## 4. Screenshots

1. LOGIN

![Login](./screenshots/login.png)

2. REGISTER

![Register](./screenshots/register.png)

3. DASHBOARD

![Dashboard](./screenshots/dashboard.png)

4. INVENTORY

![Inventory](./screenshots/inventory.png)

5. ADD ITEM

![Add Item](./screenshots/add_item.png)

6. ADD STOCK

![Add Stock](./screenshots/add_stock.png)

7. REDUCE STOCK

![Reduce Stock](./screenshots/reduce_stock.png)

8. UPDATE STOCK

![Set Stock](./screenshots/update_stock.png)

9. BILL

![Bill](./screenshots/bill.png)
