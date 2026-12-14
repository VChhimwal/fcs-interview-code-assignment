# Case Study Scenarios to discuss

## Scenario 1: Cost Allocation and Tracking
**Situation**: The company needs to track and allocate costs accurately across different Warehouses and Stores. The costs include labor, inventory, transportation, and overhead expenses.

**Task**: Discuss the challenges in accurately tracking and allocating costs in a fulfillment environment. Think about what are important considerations for this, what are previous experiences that you have you could related to this problem and elaborate some questions and considerations

**Questions you may have and considerations:**

- How are we tracking costs currently?
- Where is the data today, and who owns it?
- How up to date must it be: daily, weekly or monthly?
- Are some of these costs shared, such as overhead or a transport facility that supplies several stores?
- Which decisions should this data support? For example, is a warehouse doing well, and which numbers would show that?

Considerations:
- Shared costs are the hardest part. The rules to split them should be simple and agreed with finance, for example transport by volume and overhead by used capacity. If the rules change at some point, the old ones should stay documented, so that we can still calculate past expenses and reports accurately.
- All systems need the same identifiers for warehouses, stores and products. Otherwise, costs end up in the wrong place or are counted twice.
- Costs can arrive late. An invoice can come weeks after the work, so I would store both the date of the cost and the date it was recorded. Until the invoice arrives, reports can use an expected amount, clearly marked as not final.
- Costs must be traceable. Every correction to a cost should be recorded as a new transaction, so that we can always trace back what changed.
- I would start small, with a few warehouses and the largest cost types, and compare the totals with finance before extending it.

## Scenario 2: Cost Optimization Strategies
**Situation**: The company wants to identify and implement cost optimization strategies for its fulfillment operations. The goal is to reduce overall costs without compromising service quality.

**Task**: Discuss potential cost optimization strategies for fulfillment operations and expected outcomes from that. How would you identify, prioritize and implement these strategies?

**Questions you may have and considerations:**

Questions I would ask first:
- What are the largest costs today, and how do they differ between warehouses?
- Which service levels must not get worse, for example delivery time or product availability? If we have to make a trade-off, what should we prioritize?
- What should we consider as fixed while optimizing, for example rent or transport contracts?

Possible strategies:

| Strategy | Expected outcome | Risk |
|---|---|---|
| Combine deliveries to stores in the same area | Fewer trips, lower transport costs | Slower delivery |
| Supply each store from the closest suitable warehouse | Shorter distances | Needs reliable stock data |
| Keep less stock of slow-selling products | Less money and space tied up | Products may run out |
| Merge or replace warehouses that are mostly empty | Lower fixed costs | One-time moving costs |

How I would approach it:
- Identify: compare the cost per unit between warehouses, using the data from scenario 1, and look into the biggest differences.
- Prioritize: rank the ideas by expected saving, effort and risk, and start with the ones that save a lot for little effort.
- Implement: try it in one location, measure both cost and service before and after, and only then extend it or stop.

## Scenario 3: Integration with Financial Systems
**Situation**: The Cost Control Tool needs to integrate with existing financial systems to ensure accurate and timely cost data. The integration should support real-time data synchronization and reporting.

**Task**: Discuss the importance of integrating the Cost Control Tool with financial systems. What benefits the company would have from that and how would you ensure seamless integration and data synchronization?

**Questions you may have and considerations:**

Questions I would ask first:
- Which system is the source of truth for which data?
- What does "real-time" mean here: seconds, or is hourly or daily enough? Real-time is more expensive to build and run.
- What do the financial systems support: events, APIs or only files?
- Who is responsible when a synchronization fails?

Without this integration, someone has to copy numbers between the systems, which takes time, causes mistakes and shows cost problems too late. With it, finance and operations work with the same numbers and can react sooner.

How I would ensure a reliable integration:
- To avoid losing data, save the change and the message in the same transaction, and send the message afterwards with retries (outbox pattern).
- Give every message a unique ID, so that receiving it twice does not book the cost twice.
- Compare the totals of both systems on a fixed schedule, for example every day, and report the differences.
- Keep the connection behind an interface, so that a financial system can be replaced without changing the business rules.

## Scenario 4: Budgeting and Forecasting
**Situation**: The company needs to develop budgeting and forecasting capabilities for its fulfillment operations. The goal is to predict future costs and allocate resources effectively.

**Task**: Discuss the importance of budgeting and forecasting in fulfillment operations and what would you take into account designing a system to support accurate budgeting and forecasting?

**Questions you may have and considerations:**

Budgeting and forecasting help to plan staff, space and stock in time, and to notice early when costs develop differently than expected.

Questions I would ask first:
- For which period and level is it needed: per month or year, per warehouse, store or cost type?
- How much reliable history is available?
- Which changes are already known, such as promotions, new stores or warehouse replacements?
- Who is responsible for the budget, and what happens when it needs to change during the year?

What I would take into account:
- Fixed and variable costs are different. Rent stays the same, or the change is known in advance, while transport and labor depend on volume. So I would forecast the volume first and calculate the variable costs from it.
- The forecast should include seasons, promotions, price increases, and the maximum capacity of warehouses and locations.
- I would start simple, for example with last year's numbers plus the known changes, and only use a more advanced model if it is clearly more accurate.
- Show budget, forecast and actual costs side by side, with an alert when the difference is too large.

## Scenario 5: Cost Control in Warehouse Replacement
**Situation**: The company is planning to replace an existing Warehouse with a new one. The new Warehouse will reuse the Business Unit Code of the old Warehouse. The old Warehouse will be archived, but its cost history must be preserved.

**Task**: Discuss the cost control aspects of replacing a Warehouse. Why is it important to preserve cost history and how this relates to keeping the new Warehouse operation within budget?

**Questions you may have and considerations:**

Questions I would ask first:
- Why is the warehouse replaced, and what saving is expected?
- Do both warehouses run in parallel for some time, and who pays for that? If not, how does it impact the service during the replacement?
- How long must the cost history be kept?

Why the cost history matters:
- Without it, nobody can tell whether the new warehouse is really cheaper.
- It is the best starting point for the budget of the new warehouse, adjusted for differences in capacity, rent and staff.
- It is needed for audits and future reports.

Considerations:
- The Business Unit Code is not enough to identify a warehouse, because the old and the new one share it. I would link every cost to the ID of the warehouse itself, and use the code to show the history of the whole business unit. The code assignment already supports this, as the old warehouse is archived with its own ID and dates.
- Costs can still arrive after archiving, such as a last energy bill. It must be possible to book them on the old warehouse.
- Keep one-time costs separate, such as moving the stock or running both warehouses at once. Otherwise, the new warehouse looks more expensive than it is.
- Compare the cost per unit instead of the total, as the capacities can differ. In the beginning, I would compare it with the budget more often, so that there is time to react.

## Instructions for Candidates
Before starting the case study, read the [BRIEFING.md](BRIEFING.md) to quickly understand the domain, entities, business rules, and other relevant details.

**Analyze the Scenarios**: Carefully analyze each scenario and consider the tasks provided. To make informed decisions about the project's scope and ensure valuable outcomes, what key information would you seek to gather before defining the boundaries of the work? Your goal is to bridge technical aspects with business value, bringing a high level discussion; no need to deep dive.
