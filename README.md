# MarketSim

This project uses [Gradle](https://gradle.org/) and a multi-module layout.

## Modules

- `simulation` (Kotlin/JVM)
- `ui:composeApp` (Kotlin Multiplatform Compose app)

## Common Tasks

Use the Gradle wrapper from the project root:

- `./gradlew :simulation:test`
- `./gradlew :simulation:build`
- `./gradlew :ui:composeApp:run`
- `./gradlew :ui:composeApp:wasmJsBrowserDevelopmentRun`
- `./gradlew build`
- `./gradlew clean`

This project uses a central version catalog at `gradle/libs.versions.toml` and enables build/configuration cache in `gradle.properties`.

## Design Patterns Used

- **Strategy Pattern** (`simulation/src/main/kotlin/marketsim/core/Strategy.kt`): Used to encapsulate pricing and market-clearing algorithms, allowing different pricing models to be selected without modifying the market logic.
- **Observer Pattern** (`simulation/src/main/kotlin/marketsim/core/Observer.kt`): Used to notify the user interface, logging, and metrics components of market updates without coupling them to the core simulation.
- **State Pattern** (`simulation/src/main/kotlin/marketsim/core/State.kt`): Used to model the market lifecycle (e.g., closed, open, clearing, settled) and vary market behavior without conditional logic.
- **Factory Pattern** (`simulation/src/main/kotlin/marketsim/core/Agent.kt`): Used to create and configure market agents, decoupling agent construction from the simulation engine.

## Foundational Classes & OO Principles

The `simulation` module contains most of the OO principles

-   **Foundational Classes**:
    -   `Agent` (Abstract Base Class): Represents all market participants.
    -   `Market`: The core engine managing the order book and simulation loop.
    -   `Order`, `Trade`: Immutable data classes representing fundamental market entities.
    -   `MarketSnapshot`: A read-only view of the market state provided to agents.

-   **Coding to Abstractions**:
    -   The `Market` depends on interfaces (`PricingStrategy`, `ClearingStrategy`) rather than concrete classes.
    -   Agents interact with the `MarketSnapshot` interface, preventing unauthorized modification of the market state.

-   **Polymorphism**:
    -   `PricingStrategy` has multiple implementations (`BuyerPricingStrategy`, `SellerPricingStrategy`, `MidpointPricingStrategy`) that behave differently. The `Market` calls `determinePrice()` polymorphically, indifferent to the specific strategy in use.
    -   `MarketState` subclasses (`OpenState`, `ClosedState`) provide polymorphic implementations of lifecycle methods like `submitOrder()`.

-   **Dependency Injection**:
    -   Strategies (`PricingStrategy`, `ClearingStrategy`) are injected into the `Market` constructor.
    -   The `Simulation` class receives a `SimulationConfig` object containing these strategies and an `AgentFactory`, allowing the entire simulation configuration to be defined externally and injected.

## Testing

The project includes meaningful unit tests covering critical logic in the `simulation` module. Examples: 

1.  **Agent Behavior**: `AgentAndFactoryTest` verifies that a `RandomBuyer` submits buy orders within the configured price and quantity ranges.
2.  **Order Book Management**: `MarketAndStateTest` ensures the `OrderBook` correctly tracks the best bid/ask prices and open order counts.
3.  **Order Cancellation**: `MarketAndStateTest` verifies that `cancel()` and `cancelAllPending()` correctly update order statuses to `CANCELLED`.
4.  **Market Lifecycle**: Tests ensure that orders cannot be submitted when the market is in the `CLOSED` state.
5.  **State Management**: `MarketAndStateTest` confirms that `pruneSettled()` correctly removes old filled/cancelled orders to keep memory usage in check.

Run tests with: `./gradlew :simulation:test`
