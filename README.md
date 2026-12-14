# Job Queue
Job Queue is a **java** and **redis** based CLI application(PicoCli) that allows you to submit, schedule and execute jobs.

The jobs are stored in redis queue and processed by a worker pool. The application follows **FIFO** when executing queued jobs. 

Use **exit** or **quit** command which cleanly releases the resource it holds. If you **force kill** it, resource might not get released correctly since graceful shutdown hooks may not gurantee releasing the resource.

# Run this command before running the application in the terminal, Else it will not work as intended
```bash
JOBQUEUE_ALLOW_COMMANDS=true
JOBQUEUE_HOME=(set the path where the commands are saved, Defaults to current location)
JOBQUEUE_COMMAND_TIMEOUT_SECONDS=(seconds, defaults to 300)
```

# Requirements
1. Java 21
2. Maven
3. Redis
4. Docker (optional, but convinient for running Redis locally)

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
4. Run this command after confirming that you are in the root folder which is **/jobqueue**
```bash
mvn -q compile exec:java
```
**Note: On windows docker desktop is recommened since it is easy to download and use and convinient for running redis locally**

# Very Important before running commands.
I am splitting the given input into tokens by using space as a delimiter. So when writing a **payload** or things that are separated by space but gives meaning when they are together, in this case use **double quotes** or **single quotes** for defining a list of words. such as **"Hi How are you"**, it will be treated as a single field if you do **hi how are you** it will be considered as multiple values and picocli prints Unmatched argument at index N and the command fails. 

# Commands & Its is use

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
add -t <type> -p <paylaod> -d <ms>
```
Make sure to enter the delay in ms.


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

```bash

2.Resize Command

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
-c is a cron expression such as "* * * * *" make sure to enter cron epression enclosed by a double quote.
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
 
## Registry Commands
1. Add command
```bash
handler add -t <type> -c <command>
```
-t means the type of the handler, It just indicates the name of the handler. If you enter type that is already in the system, it will get updated to the new command.
-c means the command that needs to be executed by that handler.

2. Remove handler
```bash
handler remove -t <type>
```
-t means the name of the handler that needs to be deleted from the registry. 

3. List handler
```bash
handler list -l <limit>[optional defaults to 10] <x> -m <asc|desc>
```
-l means the number of registered that needs to be displayed.
-m is the sort mode for the type, enter "asc" or "desc" order.

# Zine

**pdf format of zine is stored/located in /images**

# Security Note
anyhow having access to your redis, can run commands without your permission if the cli is running.

# License

# Known Limitation
1. When ever a job fires it might affect the formatting of the **JobQueue>** in the CLI. One to way to bring back the JobQueue> is by pressing the enter button which gives a fresh prompt.