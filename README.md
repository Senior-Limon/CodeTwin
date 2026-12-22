*Analyze your java project with "CodeT"*
(it's just a prototype with local db, all functions works correct!)


CodeT can:
-detect a type of project (service or monolith); 
-find all .java classes;
-find all relation between classes(implements, extends, use);
-find all relation betwenn services (kafka/rabbit, http, gRPC);
-detect and show what type class has(class or interface);
-detect a logic function of classes (controller, dto, service, exception, entity, repositoty, mapper, config, other and so on);
-show real code of selected class;
-store you own project in indexed storage (remote server).


In the future:
-more programming language (c#, python, go, js, and so on);
-microservice archt as a main archt (now codeT it just a mono);
-m.b API for using in other projects;
-AI analyzer;
-AI helper.

CodeTwin microservice project analyze in 4 part

1 part: load a zip file

<img width="3166" height="1656" alt="image" src="https://github.com/user-attachments/assets/58eb3d71-31cb-43bf-93db-d8ca49ca6e3a" />

2 part: services

<img width="3200" height="1660" alt="image" src="https://github.com/user-attachments/assets/62052f7e-886c-45c8-be4d-7d84fc223533" />

3 part: selecct one service and see a classes

<img width="3200" height="1668" alt="image" src="https://github.com/user-attachments/assets/1ab35c71-8d46-43d7-8705-053951180e63" />

4 part: real class code (of selected one)

<img width="3200" height="1654" alt="image" src="https://github.com/user-attachments/assets/98156b70-0892-4ce8-8740-2ed78085dbb7" />

and also user can check he's profile, read a "adout" page, "privace" and so on.





You can ask: why so many html code, but it's a backend project? it's becouse my java backend just return a information about project, and UI take it and draw all graphs, relations, classes, it's realy difficult.
