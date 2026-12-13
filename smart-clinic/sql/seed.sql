-- Demo data for MySQL. Run AFTER sql/schema.sql:  mysql -u root -p clinic < sql/seed.sql
-- (Set demo.seed=false in config.properties if you load this file instead of the built-in Java seeder.)

INSERT INTO doctors(full_name,code,specialization,fee,shift_start,shift_end,slot_minutes,active) VALUES
('Dr. Mehta','CARD','Cardiology',400,'09:00','17:00',15,1),
('Dr. Rao','GEN','General Medicine',300,'09:00','17:00',15,1),
('Dr. Singh','PED','Paediatrics',350,'10:00','16:00',15,1),
('Dr. Khan','ENT','ENT',450,'09:00','13:00',15,1);
INSERT INTO patients(full_name,age,gender,phone,address,blood_group,registered_on) VALUES
('Rajesh Kumar',62,'M','9876543210','Phase 1, Mohali','A+',CURDATE()),
('Sunita Devi',68,'F','9876543211','Phase 2, Mohali','B+',CURDATE()),
('Gurpreet Gill',72,'M','9876543212','Phase 3, Mohali','O+',CURDATE()),
('Harbhajan Singh',75,'F','9876543213','Phase 4, Mohali','AB+',CURDATE()),
('Kamla Sharma',81,'M','9876543214','Phase 5, Mohali','O-',CURDATE()),
('Anita Sharma',41,'F','9876543215','Phase 6, Mohali','A-',CURDATE()),
('Rohit Verma',48,'M','9876543216','Phase 7, Mohali','B-',CURDATE()),
('Priya Nair',55,'F','9876543217','Phase 8, Mohali','A+',CURDATE()),
('Manpreet Kaur',10,'M','9876543218','Phase 9, Mohali','B+',CURDATE()),
('Amit Patel',17,'F','9876543219','Phase 10, Mohali','O+',CURDATE()),
('Neha Joshi',24,'M','9876543220','Phase 11, Mohali','AB+',CURDATE()),
('Vikram Bedi',31,'F','9876543221','Phase 1, Mohali','O-',CURDATE()),
('Simran Kaur',38,'M','9876543222','Phase 2, Mohali','A-',CURDATE()),
('Deepak Rao',45,'F','9876543223','Phase 3, Mohali','B-',CURDATE()),
('Pooja Khan',52,'M','9876543224','Phase 4, Mohali','A+',CURDATE()),
('Arun Mehta',7,'F','9876543225','Phase 5, Mohali','B+',CURDATE()),
('Jasleen Kaur',14,'M','9876543226','Phase 6, Mohali','O+',CURDATE()),
('Sanjay Gupta',21,'F','9876543227','Phase 7, Mohali','AB+',CURDATE()),
('Ritu Singh',28,'M','9876543228','Phase 8, Mohali','O-',CURDATE()),
('Karan Malhotra',35,'F','9876543229','Phase 9, Mohali','A-',CURDATE()),
('Tanya Arora',42,'M','9876543230','Phase 10, Mohali','B-',CURDATE()),
('Mohit Chopra',49,'F','9876543231','Phase 11, Mohali','A+',CURDATE()),
('Divya Sethi',56,'M','9876543232','Phase 1, Mohali','B+',CURDATE()),
('Naveen Reddy',11,'F','9876543233','Phase 2, Mohali','O+',CURDATE()),
('Aisha Siddiqui',18,'M','9876543234','Phase 3, Mohali','AB+',CURDATE()),
('Lakshay Bansal',25,'F','9876543235','Phase 4, Mohali','O-',CURDATE()),
('Komal Thakur',32,'M','9876543236','Phase 5, Mohali','A-',CURDATE()),
('Yash Dhawan',39,'F','9876543237','Phase 6, Mohali','B-',CURDATE()),
('Ira Kapoor',46,'M','9876543238','Phase 7, Mohali','A+',CURDATE()),
('Mohan Lal',53,'F','9876543239','Phase 8, Mohali','B+',CURDATE());
-- 12 completed visits today (patient ids 1..30, doctor ids 1..4), one token sequence per doctor
INSERT INTO appointments(patient_id,doctor_id,visit_date,slot_start,status,priority,token_no,checkin_time,start_time,end_time,reason) VALUES
(4,1,CURDATE(),TIMESTAMP(CURDATE(),'09:00:00'),'COMPLETED',1,1,TIMESTAMP(CURDATE(),'09:00:00'),DATE_ADD(TIMESTAMP(CURDATE(),'09:00:00'),INTERVAL 4 MINUTE),DATE_ADD(TIMESTAMP(CURDATE(),'09:00:00'),INTERVAL 14 MINUTE),'Consultation'),
(6,2,CURDATE(),TIMESTAMP(CURDATE(),'09:00:00'),'COMPLETED',2,1,TIMESTAMP(CURDATE(),'09:02:00'),DATE_ADD(TIMESTAMP(CURDATE(),'09:02:00'),INTERVAL 9 MINUTE),DATE_ADD(TIMESTAMP(CURDATE(),'09:02:00'),INTERVAL 19 MINUTE),'Consultation'),
(8,3,CURDATE(),TIMESTAMP(CURDATE(),'09:00:00'),'COMPLETED',2,1,TIMESTAMP(CURDATE(),'09:04:00'),DATE_ADD(TIMESTAMP(CURDATE(),'09:04:00'),INTERVAL 14 MINUTE),DATE_ADD(TIMESTAMP(CURDATE(),'09:04:00'),INTERVAL 24 MINUTE),'Consultation'),
(10,4,CURDATE(),TIMESTAMP(CURDATE(),'09:00:00'),'COMPLETED',2,1,TIMESTAMP(CURDATE(),'09:06:00'),DATE_ADD(TIMESTAMP(CURDATE(),'09:06:00'),INTERVAL 19 MINUTE),DATE_ADD(TIMESTAMP(CURDATE(),'09:06:00'),INTERVAL 29 MINUTE),'Consultation'),
(12,1,CURDATE(),TIMESTAMP(CURDATE(),'09:15:00'),'COMPLETED',2,2,TIMESTAMP(CURDATE(),'09:08:00'),DATE_ADD(TIMESTAMP(CURDATE(),'09:08:00'),INTERVAL 24 MINUTE),DATE_ADD(TIMESTAMP(CURDATE(),'09:08:00'),INTERVAL 34 MINUTE),'Consultation'),
(14,2,CURDATE(),TIMESTAMP(CURDATE(),'09:15:00'),'COMPLETED',2,2,TIMESTAMP(CURDATE(),'09:10:00'),DATE_ADD(TIMESTAMP(CURDATE(),'09:10:00'),INTERVAL 29 MINUTE),DATE_ADD(TIMESTAMP(CURDATE(),'09:10:00'),INTERVAL 39 MINUTE),'Consultation'),
(16,3,CURDATE(),TIMESTAMP(CURDATE(),'09:15:00'),'COMPLETED',2,2,TIMESTAMP(CURDATE(),'09:12:00'),DATE_ADD(TIMESTAMP(CURDATE(),'09:12:00'),INTERVAL 34 MINUTE),DATE_ADD(TIMESTAMP(CURDATE(),'09:12:00'),INTERVAL 44 MINUTE),'Consultation'),
(18,4,CURDATE(),TIMESTAMP(CURDATE(),'09:15:00'),'COMPLETED',2,2,TIMESTAMP(CURDATE(),'09:14:00'),DATE_ADD(TIMESTAMP(CURDATE(),'09:14:00'),INTERVAL 39 MINUTE),DATE_ADD(TIMESTAMP(CURDATE(),'09:14:00'),INTERVAL 49 MINUTE),'Consultation'),
(20,1,CURDATE(),TIMESTAMP(CURDATE(),'09:30:00'),'COMPLETED',2,3,TIMESTAMP(CURDATE(),'09:16:00'),DATE_ADD(TIMESTAMP(CURDATE(),'09:16:00'),INTERVAL 8 MINUTE),DATE_ADD(TIMESTAMP(CURDATE(),'09:16:00'),INTERVAL 18 MINUTE),'Consultation'),
(22,2,CURDATE(),TIMESTAMP(CURDATE(),'09:30:00'),'COMPLETED',2,3,TIMESTAMP(CURDATE(),'09:18:00'),DATE_ADD(TIMESTAMP(CURDATE(),'09:18:00'),INTERVAL 13 MINUTE),DATE_ADD(TIMESTAMP(CURDATE(),'09:18:00'),INTERVAL 23 MINUTE),'Consultation'),
(24,3,CURDATE(),TIMESTAMP(CURDATE(),'09:30:00'),'COMPLETED',2,3,TIMESTAMP(CURDATE(),'09:20:00'),DATE_ADD(TIMESTAMP(CURDATE(),'09:20:00'),INTERVAL 18 MINUTE),DATE_ADD(TIMESTAMP(CURDATE(),'09:20:00'),INTERVAL 28 MINUTE),'Consultation'),
(26,4,CURDATE(),TIMESTAMP(CURDATE(),'09:30:00'),'COMPLETED',2,3,TIMESTAMP(CURDATE(),'09:22:00'),DATE_ADD(TIMESTAMP(CURDATE(),'09:22:00'),INTERVAL 23 MINUTE),DATE_ADD(TIMESTAMP(CURDATE(),'09:22:00'),INTERVAL 33 MINUTE),'Consultation');
INSERT INTO consultations(appt_id,diagnosis,prescription,notes,follow_up_date,fee_charged,completed_at)
SELECT a.appt_id,'Viral fever','Tab. as advised for 5 days','',NULL,d.fee,a.end_time FROM appointments a JOIN doctors d ON d.doctor_id=a.doctor_id WHERE a.status='COMPLETED' AND a.visit_date=CURDATE();
-- Users (password = SHA-256(salt + password), exactly what AuthService computes). Passwords: admin123 / priya123
INSERT INTO users(username,password_hash,salt,role,doctor_id,must_change) VALUES
('admin',SHA2(CONCAT('0a1b2c3d','admin123'),256),'0a1b2c3d','ADMIN',NULL,1),
('priya',SHA2(CONCAT('4e5f6a7b','priya123'),256),'4e5f6a7b','RECEPTIONIST',NULL,0);
