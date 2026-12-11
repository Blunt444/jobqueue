# Job Queue
Job Queue is a **java** and **redis** based CLI application(PicoCli) that allows you to submit, schedule and execute jobs.

The jobs are stored in redis queue and processed by a worker pool. The application follows **FIFO** when executing queued jobs. 

Use **exit** command which cleanly releases the resource it holds. If you **force kill** it, resource might not get released correctly since graceful shutdown hooks may not gurantee releasing the resource.

# Requirements
1. Java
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
I am splitting the given input into tokens by using space as a delimiter. So when writing a **payload** or things that are separated by space but gives meaning when they are together, in this case use **double quotes** for defining a list of words. such as **"Hi How are you"**, it will be treated as a single field if you do **hi how are you** it will be considered as multiple values and some words will be dropped by picocli. 

# Commands & Its is use

**Note: Read the Very Important before running commands sections before executing commands**

## Add a Job
Adding a job requires its type and payload to be defined correcly.
```bash
add -t <type> -p <payload>
```

## List Jobs in a queue
```bash
list -l <limit>(optional defaults to 10) -s <state>
``` 
Here -l denotes how many jobs needed to be listed from the queue and -s denotes the state of the queue such as "waiting", "scheduled", "dead" and so on.

## Stats of the queue
```bash
stats
```
Running this command shows how many jobs are there in the respective queues.

## Worker Commands

```bash
worker -t <n>(optinal default to 4)
```
Here -t denotes no of threads. Running this command creates a worker pool with given thread size. Creating a worker pool is must for executing jobs.

```bash
worker resize -t <type>["up" or ""down"] -s <size>
```
Here the -t denotes whether the worker pool needs to be scaled up or down to the provided size in the command "-s size".

## Dead Command
```bash
dead --id <id> 
```
Running this command with a proper dead job id will requeue that particular job from dead to waiting, giving a chance for it to run again.

## Schedules Commands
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
schedule list -l <limit> -t <type> -m <sort mode>
```
-l means the number of schedules you want to get displayed.
-t means whether the schedule want to be displayed based on "id" or "createdat"
-m means the sort mode. "asc" for ascending and "desc" for descending"
 
## Registry Commands

# Zine

**pdf format of zine is stored/located in /images**

# License

# Known Limitation
1. When ever a job fires it might affect the formatting of the **JobQueue>** in the CLI. One way to avoid is when defining a registry add a print statement at last.