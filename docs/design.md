# Scythe - Logical Design

## 1. Overview & Node Roles

Scythe is a distributed system thah gathers idle computational capacity across office workstations into a shared logical cluster, without requiring dedicated servers.

Every computer in the network runs the same software and acts as a **Node**. At a logical level, a node operates across three distinct roles depending on the situation:

* **Requester (Client):** Submits computational jobs to the network and retrieves the final results.
* **Worker (Executor):** Lends unused local hardware (CPU, RAM, GPU) to run jobs assigned by the network, while ensuring the computer remains responsive and safe for its primary user.
* **Coordinator (Leader):** Only one active node takes on this role at any given time. It receives incoming jobs, tracks which nodes have free resources, assigns tasks, and handles reassignments if a node disconnects or stops sharing.

## 2. Logical Node Architecture

1. **User Interface:** Allows the user to submit job and set local sharing limits.
2. **Local Guardian:** Monitors local hardware usage and manages execution.
3. **Executor:** Runs the assigned computational tasks in the background.
4. **State:** Saves checkpoints of paused jobs.
5. **Network:** Discovers other active computers on the network, shares availability updates, and elects a new Coordinator if the current one goes offline.
6. **Controller (Active only on Coordinator):** Manages the job queue and matches jobs to available Workers.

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
7. **Automatic Preemption & Checkpointing:** If local usage becomes too high for the owner, the Worker pauses the guest job, saves a checkpoint, and returns it to the Controller.
8. **Checkpoint Resume:** A paused job is reassigned to another free Worker and continues running from its last saved checkpoint.

### Cluster Coordination
9. **Dynamic Coordinator Election:** Active nodes automatically elect a single Coordinator; if the Coordinator goes offline, the remaining nodes elect a replacement without losing queued jobs.
