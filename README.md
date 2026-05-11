# Secure Peer-to-Peer Wallet & UPI Simulation System

A banking-grade RESTful API simulating a peer-to-peer digital wallet system using UPI identifiers. Designed with enterprise-level backend architecture to handle extreme concurrency, distributed transaction failures, and strict data integrity.

## 🚀 Tech Stack
* **Language:** Java 17
* **Framework:** Spring Boot 3.x
* **Data Access:** Spring Data JPA, Hibernate
* **Database:** MySQL (Configured for strict ACID compliance)
* **Logging & Observability:** SLF4J with Mapped Diagnostic Context (MDC)
* **Tools:** Lombok, Maven, Postman

---

## 🏗️ System Architecture & Flow

The following sequence diagram outlines the core Double-Entry Ledger and distributed failure handling (Saga Pattern) implemented in the system.

```mermaid
sequenceDiagram
    participant User as Sender (UPI)
    participant API as Gateway & API
    participant WalletDB as Wallet DB (Locked)
    participant Ledger as Transaction Ledger
    participant External as Receiver Bank

    User->>API: Initiates ₹1000 Transfer
    API->>WalletDB: Acquire Pessimistic Write Lock
    WalletDB-->>API: Lock Granted & Balance Read
    API->>WalletDB: Deduct ₹1000 (Commit)
    API->>Ledger: Log Status: PENDING
    API->>External: Forward transfer to receiver network
    
    alt Network Success
        External-->>API: 200 OK
        API->>Ledger: Update Status: SUCCESS
    else Network Failure / Timeout (Saga Pattern)
        External-->>API: 504 Timeout
        API->>Ledger: Update Status: FAILED
        API->>WalletDB: Re-acquire Lock
        API->>WalletDB: Credit ₹1000 (Refund)
        API->>Ledger: Log Status: REFUNDED (Compensating Tx)
    end
```
## 💡 Key Engineering Features

### 1. 🗄️ Database-Level Concurrency Control
Financial applications cannot rely solely on application-level thread safety. This system utilizes strict database locks to guarantee zero data corruption during highly concurrent API traffic.

#### 🔒 Pessimistic Locking (Defeating the "Double Spend")
* **The Problem:** A user has ₹1,000 and rapidly clicks "Send ₹1000" to two different friends. Without locks, two simultaneous threads read the balance as ₹1000, both deduct ₹1000, and the bank loses money.
* **The Solution:** The `transferMoney` method utilizes `@Lock(LockModeType.PESSIMISTIC_WRITE)`.
* **How it works:** Thread A acquires an exclusive row-level lock (`SELECT ... FOR UPDATE` in MySQL). Thread B is physically blocked by the database from reading that row until Thread A finishes the transfer and commits. Thread B then reads the updated balance of ₹0 and throws an `InsufficientBalanceException`.

#### 🔄 Optimistic Locking (Defeating the "Lost Update")
* **The Problem:** Admin A and Admin B open the same user's profile at the same time. Admin A updates the user's email and saves. Admin B then clicks save to freeze the account. Admin B's save overwrites and completely erases Admin A's email update.
* **The Solution:** The `Wallet` entity is annotated with `@Version`.
* **How it works:** This creates a version tracker for passive updates. If Admin B tries to save using an older version of the data, Hibernate throws an `OptimisticLockException` and aborts the transaction, preserving Admin A's data.

---

### 2. 🌐 Distributed Transaction Orchestration (Saga Pattern)
In a distributed UPI environment, a transaction debit happens locally, while the credit relies on an external bank network.

* **The Challenge:** If the external bank times out, the local database cannot simply "roll back" the debit transaction, as it has already been committed to free up the row lock.
* **The Solution:** This system implements the **Saga Orchestrator Pattern**. It catches external network failures and autonomously issues a **Compensating Transaction** (a localized refund), ensuring double-entry ledger accuracy without causing database deadlocks.

---

### 3. 🔍 Distributed Tracing (Observability)
To maintain enterprise-level supportability, the system tracks requests across their entire lifecycle.

* **Implementation:** A custom `OncePerRequestFilter` injects a unique `trackingId` into the **SLF4J MDC** (Mapped Diagnostic Context).
* **Logging:** This ID is automatically appended to every server log associated with that specific request.
* **Client Resolution:** The ID is returned to the client in the API response headers and in the JSON body during error scenarios. This allows support engineers to instantly isolate and track a specific failed transaction out of millions of concurrent server logs.

---

### 4. 🛡️ Secure File & Metadata Handling
The system securely processes Know Your Customer (KYC) compliance uploads.

* **Multipart Processing:** Implements multipart form data consumption (`@RequestPart`) to simultaneously process structured JSON payloads (KYC Details) and binary files (ID Documents) in a single request.
* **Storage Security:** Files are securely written to the server's disk using dynamically generated UUIDs to prevent path traversal and overwrite attacks.
* **Database Optimization:** The database strictly stores the file path reference rather than BLOBs, keeping the relational database lightweight and performant.

## 📡 API Endpoints

Below is the list of available REST API endpoints exposed by the system:

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `POST` | `/api/v1/wallet/kyc/upload` | Accepts multipart data (User JSON + Document) for KYC verification. |
| `POST` | `/api/v1/admin/kyc/{kycId}/approve` | Mints an empty wallet and generates the unique UPI ID. |
| `POST` | `/api/v1/wallet/fund` | Webhook to simulate external bank deposits into a local wallet. |
| `POST` | `/api/v1/wallet/transfer` | Core UPI peer-to-peer transfer engine with pessimistic locking. |
| `POST` | `/api/v1/wallet/simulate-failure` | Triggers the distributed Saga compensation workflow (refund process). |