# Scythe - Logical Design

## 1. Overview & Node Roles

Scythe is a distributed system thah gathers idle computational capacity across office workstations into a shared logical cluster, without requiring dedicated servers.

Every computer in the network runs the same software and acts as a **Node**. At a logical level, a node can take on two roles, even at the same time:

* **Requester (Client):** Submits computational jobs, chooses the Worker for each one, reassigns them if a Worker disconnects or stops sharing, and retrieves the final results.
* **Worker (Executor):** Lends unused local hardware (CPU, RAM) to run the jobs in its own queue, while ensuring the computer remains responsive and safe for its primary user.

There is no central coordinator: each node makes its own scheduling decisions.

## 2. Logical Node Architecture

1. **User Interface:** Allows the user to submit job and set local sharing limits.
2. **Local Guardian:** Monitors local hardware usage and manages execution.
3. **Executor:** Runs the assigned computational tasks in the background.
4. **State:** Saves checkpoints of paused jobs.
5. **Network:** Discovers other active computers on the network and exchanges heartbeats with them.
6. **Scheduler:** Chooses the Worker for each submitted job, based on the heartbeats received from the other nodes.
7. **Job Queue:** Holds the jobs waiting to run on the local Worker.

## 3. Functional Requirements

### Access & Security
1. **Authentication:** Users (via CLI) and new nodes joining the network must log in to get an access token.
2. **Authorized Access:** Only requests with a valid token can submit jobs, read results, or join the cluster.

### Job Submission & Lifecycle
3. **Job Submission:** A user can submit a single computational job via the CLI.
4. **Idempotent Submission:** If the same job submission is sent multiple times, it is executed only once.
5. **Result Retrieval:** Once a job finishes, the user gets the output result via the CLI.

### Workstation Protection & Preemption
6. **Residual Capacity Sharing:** Each Worker measures free hardware capacity in real time and can run guest jobs alongside light owner activity.
7. **Automatic Preemption & Checkpointing:** If local usage becomes too high for the owner, the Worker pauses the guest job, saves a checkpoint, and returns it to the Requester.
8. **Checkpoint Resume:** The Requester reassigns a paused job to another available Worker, where it continues running from its last saved checkpoint.

### Distributed Scheduling
9. **Heartbeats:** Each node periodically sends the other nodes its queue length and the hardware information needed for scheduling.
10. **Worker Selection:** The submitting node chooses the Worker using the heartbeats and the round-trip time.
11. **Worker Failure:** If a Worker goes offline, the Requester resubmits the jobs it had sent to that Worker.
