package org.kodejava.example.mybatis.controllers;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.kodejava.example.mybatis.domain.Record;
import org.kodejava.example.mybatis.persistence.RecordMapper;
import org.kodejava.example.mybatis.validator.RegistrationValidator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * @author Cesardl
 */
@Controller
@RequestMapping(value = "/registration")
public class RegistrationController {

    private static final Logger logger = LogManager.getLogger(RegistrationController.class);

    // Redirect after every successful write, so a refresh does not send the form again
    private static final String REDIRECT_TO_FORM = "redirect:/app/registration";

    private RegistrationValidator validator;
    private RecordMapper recordMapper;

    @Autowired
    public void setValidator(RegistrationValidator validator) {
        this.validator = validator;
    }

    @Autowired
    public void setRecordMapper(RecordMapper recordMapper) {
        this.recordMapper = recordMapper;
    }

    @GetMapping
    public String showForm(ModelMap model) {
        logger.info("Loading records");
        List<Record> records = recordMapper.getAllRecords();
        model.addAttribute("records", records);
        logger.debug("Getting {} records", records.size());
        model.addAttribute("record", new Record());
        return "registration";
    }

    @PostMapping(value = "/add")
    public String add(@ModelAttribute(value = "record") Record record, BindingResult result, ModelMap model) {
        validator.validate(record, result);
        if (result.hasErrors()) {
            return showErrors(model);
        }
        recordMapper.saveRecord(record);
        return REDIRECT_TO_FORM;
    }

    @PostMapping(value = "/update")
    public String update(@ModelAttribute(value = "record") Record record, BindingResult result, ModelMap model) {
        validator.validate(record, result);
        if (result.hasErrors()) {
            return showErrors(model);
        }
        recordMapper.updateRecord(record);
        return REDIRECT_TO_FORM;
    }

    @PostMapping(value = "/delete")
    public String delete(@RequestParam("id") int id) {
        recordMapper.deleteRecord(id);
        return REDIRECT_TO_FORM;
    }

    /** Shows the submitted record again with its errors. */
    private String showErrors(ModelMap model) {
        model.addAttribute("records", recordMapper.getAllRecords());
        return "registration";
    }
}
