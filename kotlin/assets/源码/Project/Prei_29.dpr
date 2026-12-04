program Prei_29;

uses
  Forms,
  Rei_29 in 'REI_29.PAS' {Rei40_29};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_29, Rei40_29);
  Application.Run;
end.
