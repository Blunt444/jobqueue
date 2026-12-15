# Job Queue
Job Queue is a **java** and **redis** based CLI application(PicoCli) that allows you to submit, schedule and execute jobs.

The jobs are stored in redis queue and processed by a worker pool. The application follows **FIFO** when executing queued jobs. 

Use **exit** or **quit** command which cleanly releases the resource it holds. If you **force kill** it, resource might not get released correctly since graceful shutdown hooks may not gurantee releasing the resource.

# Set these before running the application, Else handlers will not work

Set these in the **same terminal** where you are going to run the application, before running it.

Only the first one is required, the other two are optional.

PowerShell (windows)
```powershell
$env:JOBQUEUE_ALLOW_COMMANDS = "true"
$env:JOBQUEUE_HOME = "C:\jq-test"
$env:JOBQUEUE_COMMAND_TIMEOUT_SECONDS = "300"
```

Bash (linux / mac)
```bash
export JOBQUEUE_ALLOW_COMMANDS=true
export JOBQUEUE_HOME=/home/user/jq-test
export JOBQUEUE_COMMAND_TIMEOUT_SECONDS=300
```

1. **JOBQUEUE_ALLOW_COMMANDS** must be **true**, if not every job that uses a handler will fail with "Command handlers are disabled".
2. **JOBQUEUE_HOME** is the folder where the handler commands run, so files like **do.py** are searched in this folder. Defaults to the folder you started the application from. Note: the program itself (first word of the command) is not searched in this folder on windows, so use a full path or something that is on the PATH.
3. **JOBQUEUE_COMMAND_TIMEOUT_SECONDS** is how long a command can run before it gets killed. Defaults to 300.

# Zine

![zine](images/zine.jpg)

**pdf format of zine is stored/located in /images**

# Requirements
1. Java 21
2. Maven
3. Redis (the application connects to **localhost:6379** with no password, this is fixed for now)
4. Docker (optional, but convinient for running Redis locally)

Easy way to get redis running with docker. It is bound to localhost so nobody else in your network can reach it (see **Security Note**)
```bash
docker run -d --name redis -p 127.0.0.1:6379:6379 redis:7
```

# How to Clone
1. Copy this command 
```bash
git clone https://github.com/Blunt444/jobqueue.git
```
2. Open up a terminal
3. Choose a preferred location
4. Run the Bash command provided in Step - 1

# How to run locally
1. Do all the steps provided in **How to Clone** section of the readme.
2. Run this command
```bash
cd jobqueue
```
3. Make sure redis is running and accessible by the application 
4. Set the environment variables from the section above
5. Run this command after confirming that you are in the root folder which is **/jobqueue**
```bash
mvn -q compile exec:java
```
**Note: On windows docker desktop is recommened since it is easy to download and use and convinient for running redis locally**

# Very Important before running commands.
I am splitting the given input into tokens by using space as a delimiter. So when writing a **payload** or things that are separated by space but gives meaning when they are together, in this case use **double quotes** or **single quotes** for defining a list of words. such as **"Hi How are you"**, it will be treated as a single field if you do **hi how are you** it will be considered as multiple values and picocli prints Unmatched argument at index N and the command fails. 

There is no backslash escape (**\"** does not work). If your payload has double quotes in it like json, wrap it with single quotes. such as **'{"a":1}'**. And a double quoted value can't have a double quote inside it, same for single.

# Commands and their use

**Note: Read the Very Important before running commands sections before executing commands**

## Add a Job
Adding a job requires its type and payload to be defined correcly.

Add a job without delay
```bash
add -t <type> -p <payload>
```

or 

Add a job with delay. A job with delay only gets into waiting from scheduled after waiting "<ms>"
```bash
add -t <type> -p <payload> -d <ms>
```
Make sure to enter the delay in ms.

A job only runs if there is a handler for its type and a worker is running. See **Handler Commands** and **How a job runs**.

## List Jobs in a queue
```bash
list -l <limit>(optional defaults to 10) -s <state>
``` 
-l denotes how many jobs needed to be listed from the queue.
-s denotes the state of the queue such as "waiting", "scheduled", "running", "retrying" and "dead" .
-s in the list command is mandatory.

## Stats of the queue
```bash
stats
```
Running this command shows how many jobs are there in the respective queues.

## Worker Commands
1. Start worker command

```bash
worker -t <n>(optinal default to 4)
```
Here -t denotes no of threads. Running this command creates a worker pool with given thread size. Creating a worker pool is must for executing jobs.

2. Resize Command

```bash
worker resize -t <type>["up" or "down"] -s <size>
```
Here the -t denotes whether the worker pool needs to be scaled up or down to the provided size in the command "-s size".
Works only when a worker pool is running. So please start the worker pool.

## Dead Command
```bash
dead --id <id> 
```
Running this command with a proper dead job id will requeue that particular job from dead to waiting, giving a chance for it to run again.

## Schedules Commands
A scheduler needs a worker running in order to process.
1. Add command
```bash
schedule add -c <cronExpression> -t <type> -p <payload>
```
-c is a cron expression such as "* * * * *" make sure to enter cron epression enclosed by a double quote. It has 5 fields (minute hour day-of-month month day-of-week) and it uses the local time zone of the machine.
-t is the type of the job.
-p is the actual content that needs to be processed.

2. Remove Command
```bash
schedule remove --id <id>
```
Provide the id of a schedule to get it removed from the schedules list. Get the id by using the next command(Provide the full UUID for deletion).

3. List Command
```bash
schedule list -l <limit> -t <type> -m <asc|desc>
```
-l means the number of schedules you want to get displayed.
-t means whether the schedule wants to be sort by "id" or "createdat"
-m means the sort mode. "asc" for ascending and "desc" for descending"
 
## Handler Commands
A handler tells the worker what to do for a job type. If a job type has no handler, the worker can't run it.

1. Add command
```bash
handler add -t <type> -c "<command>"
```
-t means the type of the handler, It just indicates the name of the handler. If you enter type that is already in the system, it will get updated to the new command.
-c means the command that needs to be executed by that handler. A command with spaces needs to be enclosed by either double or single quotes.

Example
```bash
handler add -t say -c "cmd /c echo {payload}"
```

How the command runs
1. The command is started directly as a program, there is no shell. So shell things like **echo**, **dir** on windows doesn't work alone, use **cmd /c echo hi** for them.
2. The payload of the job is sent to the program through **stdin**.
3. These env variables are set for the program: **JOB_ID**, **JOB_TYPE**, **JOB_ATTEMPTS**, **JOB_MAX_ATTEMPTS**.
4. You can also use these in the command and they get replaced by the job values, each one stays as a single argument even if it has spaces: **{payload}**, **{id}**, **{type}**, **{attempts}**, **{maxattempts}**.
5. Exit code **0** means the job is success. Any other exit code (or timeout) means it failed.
6. Handlers are read from redis every second, so after adding or removing one wait 1-2 seconds before adding jobs for it. The worker has to be running.

2. Remove handler
```bash
handler remove -t <type>
```
-t means the name of the handler that needs to be deleted from the registry. 

3. List handler
```bash
handler list -l <limit>[optional defaults to 10] -m <asc|desc>
```
-l means the number of handlers that needs to be displayed.
-m is the sort mode for the type, enter "asc" or "desc" order.

# How a job runs
1. A worker takes the job from waiting and it moves to running. The worker holds it for 30 seconds and keeps extending it while the handler is running.
2. If the handler succeeds the job is done and removed.
3. If the handler fails (or there is no handler for the type) nothing is reported, the job just stays in running until the 30 seconds are over. So a failed job does not retry right away.
4. After that the job goes to retrying and waits some time, 1 second after the first failure, 2 seconds after the second and so on (max 50 seconds), then it goes back to waiting.
5. Every job gets **3 attempts**. After the 3rd failed attempt the job goes to **dead**. Use the **dead** command to give it another chance.

So a job that always fails takes around 1.5 minutes to reach dead.


# Security Note
Handlers run commands on the machine where the worker is running. So anyone who can write to your redis can make your worker run any command, if a worker is running with **JOBQUEUE_ALLOW_COMMANDS=true**. 

So don't open your redis to the network, keep it on localhost only (use the docker command from the Requirements section) and don't use this on a redis that other people can access. Redis password is not supported right now.

# License
This project is licensed under the MIT License. See the [LICENSE](LICENSE) file.

# Known Limitation
1. When ever a job fires it might affect the formatting of the **JobQueue>** in the CLI. One way to bring back the JobQueue> is by pressing the enter button which gives a fresh prompt.
2. Redis address is fixed to localhost:6379.

# Photos from live run
![JObQueue CLI demo](images/demo1.png)
![JObQueue CLI demo](images/demo2.png)