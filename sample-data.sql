USE lab_readiness;
START TRANSACTION;
INSERT INTO labs VALUES (1, 'Lab A'), (2, 'Lab B'), (3, 'Lab C');
INSERT INTO computers VALUES
    (101, 1, 'A-01', 'WORKING'),
    (102, 1, 'A-02', 'WORKING'),
    (201, 2, 'B-01', 'WORKING'),
    (202, 2, 'B-02', 'WORKING'),
    (203, 2, 'B-03', 'REPAIR');
INSERT INTO software VALUES (1, 'Python'), (2, 'Jupyter');
INSERT INTO computer_software VALUES
    (101, 1), (102, 2),
    (201, 1), (201, 2), (202, 1), (202, 2), (203, 1), (203, 2);
COMMIT;
